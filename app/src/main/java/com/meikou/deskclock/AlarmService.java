package com.meikou.deskclock;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * 桌面時鐘的鬧鈴：交給 Android 系統鬧鐘（AlarmManager.setAlarmClock）準時喚醒，
 * 螢幕關閉、App 被關掉、手機重新開機後都會照常響鈴。
 * 響鈴時用前景服務播放鈴聲（走「鬧鐘」音量），並跳出可停止響鈴的通知。
 * 數字變黃、變紅閃爍由畫面（assets/index.html）負責。
 */
public class AlarmService extends Service {

    static final String ACT_FIRE = "com.meikou.deskclock.FIRE";
    static final String ACT_STOP = "com.meikou.deskclock.STOP";
    static final String EXTRA_AT = "at";

    private static final String CH_ALARM = "deskclock_alarm";
    private static final int NOTIF_ID = 2001;
    private static final String PREFS = "deskclock_alarms";
    private static final long LATE_LIMIT_MS = 10 * 60 * 1000;   // 晚超過 10 分鐘（例如關機中）就不補響

    /** 一組鬧鈴 */
    static final class Alarm {
        int id, h, m;
        boolean on, loop;
        String sound;
    }

    private static volatile boolean ringing;
    private static TimerSafe running;

    private Handler h;
    private PowerManager.WakeLock wakeLock;
    private final Runnable finish = this::stopAll;

    /* ================= 給畫面呼叫的靜態方法 ================= */

    /** 儲存三組鬧鈴並排定下一次響鈴 */
    static void apply(Context c, String json) {
        c.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("alarms", json).apply();
        scheduleNext(c);
    }

    static boolean isRinging(Context c) { return ringing && BellPlayer.get(c).isLooping(); }

    static String stateJson(Context c) {
        try {
            JSONObject o = new JSONObject();
            o.put("ringing", isRinging(c));
            o.put("nextAt", c.getSharedPreferences(PREFS, MODE_PRIVATE).getLong("nextAt", 0));
            return o.toString();
        } catch (JSONException e) {
            return "";
        }
    }

    static void stopRing(Context c) {
        BellPlayer.get(c).stop();
        ringing = false;
        TimerSafe r = running;
        if (r != null) r.post();
        else {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
                nm.cancel(NOTIF_ID);
            } catch (Throwable ignored) {}
        }
    }

    /* ================= 鬧鈴資料與排程 ================= */

    static List<Alarm> load(Context c) {
        List<Alarm> out = new ArrayList<>();
        String raw = c.getSharedPreferences(PREFS, MODE_PRIVATE).getString("alarms", null);
        if (raw == null) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Alarm a = new Alarm();
                a.id = o.optInt("id", i + 1);
                a.on = o.optBoolean("on", false);
                a.h = Math.max(0, Math.min(23, o.optInt("h", 7)));
                a.m = Math.max(0, Math.min(59, o.optInt("m", 0)));
                a.sound = o.optString("sound", "s1l");
                a.loop = o.optBoolean("loop", false) && !isSilent(a.sound);
                out.add(a);
            }
        } catch (JSONException ignored) {}
        return out;
    }

    /** 下一次響鈴的時間（毫秒）；沒有開啟的鬧鈴時回傳 -1。純邏輯，方便測試 */
    static long nextAt(List<Alarm> list, long now, TimeZone tz) {
        long best = -1;
        for (Alarm a : list) {
            if (!a.on) continue;
            Calendar cal = Calendar.getInstance(tz);
            cal.setTimeInMillis(now);
            cal.set(Calendar.HOUR_OF_DAY, a.h);
            cal.set(Calendar.MINUTE, a.m);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (cal.getTimeInMillis() <= now) cal.add(Calendar.DAY_OF_MONTH, 1);
            long t = cal.getTimeInMillis();
            if (best < 0 || t < best) best = t;
        }
        return best;
    }

    /** 這個時間點要響的鬧鈴（同一分鐘的都算） */
    static List<Alarm> dueAt(List<Alarm> list, long at, TimeZone tz) {
        Calendar cal = Calendar.getInstance(tz);
        cal.setTimeInMillis(at);
        int hh = cal.get(Calendar.HOUR_OF_DAY), mm = cal.get(Calendar.MINUTE);
        List<Alarm> out = new ArrayList<>();
        for (Alarm a : list) if (a.on && a.h == hh && a.m == mm) out.add(a);
        return out;
    }

    static void scheduleNext(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(ALARM_SERVICE);
        PendingIntent fire = fireIntent(c, 0);
        try { am.cancel(fire); } catch (Throwable ignored) {}
        long at = nextAt(load(c), System.currentTimeMillis(), TimeZone.getDefault());
        c.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putLong("nextAt", Math.max(0, at)).apply();
        if (at < 0) return;
        fire = fireIntent(c, at);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire);
                return;
            }
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, openAppIntent(c)), fire);
        } catch (Throwable e) {
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire); } catch (Throwable ignored) {}
        }
    }

    private static PendingIntent fireIntent(Context c, long at) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACT_FIRE).putExtra(EXTRA_AT, at);
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent openAppIntent(Context c) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 2, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean isSilent(String id) { return id == null || id.isEmpty() || "none".equals(id); }

    /* ================= 服務本體：響鈴 ================= */

    /** 讓靜態方法安全地通知服務（服務可能已結束） */
    private final class TimerSafe {
        void post() { if (h != null) h.post(AlarmService.this::stopAll); }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        h = new Handler(Looper.getMainLooper());
        running = new TimerSafe();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACT_STOP.equals(action)) {
            goForeground(build("鬧鈴", "已停止響鈴", false, false));
            BellPlayer.get(this).stop();
            ringing = false;
            stopAll();
            return START_NOT_STICKY;
        }
        if (!ACT_FIRE.equals(action)) {
            goForeground(build("鬧鈴", "", false, false));
            stopAll();
            return START_NOT_STICKY;
        }

        long at = intent.getLongExtra(EXTRA_AT, System.currentTimeMillis());
        List<Alarm> due = dueAt(load(this), at, TimeZone.getDefault());
        long late = System.currentTimeMillis() - at;

        String sound = null;
        boolean loop = false;
        StringBuilder ids = new StringBuilder();
        for (Alarm a : due) {
            if (ids.length() > 0) ids.append("、");
            ids.append(a.id);
            if (sound == null && !isSilent(a.sound)) sound = a.sound;
            if (a.loop) loop = true;
        }
        if (sound == null) loop = false;
        String title = due.isEmpty() ? "鬧鈴" : "鬧鈴 " + ids;
        String text = due.isEmpty() ? "" : String.format(java.util.Locale.US, "%02d:%02d", due.get(0).h, due.get(0).m);

        goForeground(build(title, text + (loop ? "・點「停止響鈴」或回到 App 停止" : ""), loop, sound != null));
        scheduleNext(this);                                   // 排好明天（或下一組）的鬧鈴

        if (due.isEmpty() || late > LATE_LIMIT_MS || sound == null) {
            // 無聲鬧鈴：只有時鐘畫面的數字變色閃爍
            h.postDelayed(finish, 1500);
            return START_NOT_STICKY;
        }
        acquireWake(loop ? BellPlayer.LOOP_LIMIT_MS + 30000 : 30000);
        if (loop) {
            ringing = true;
            BellPlayer.get(this).loop(sound);
            h.postDelayed(() -> { BellPlayer.get(this).stop(); ringing = false; stopAll(); }, BellPlayer.LOOP_LIMIT_MS);
        } else {
            BellPlayer.get(this).play(sound);
            h.postDelayed(finish, 8000);
        }
        return START_NOT_STICKY;
    }

    private void stopAll() {
        h.removeCallbacksAndMessages(null);
        if (ringing) return;                                 // 新的響鈴已開始
        releaseWake();
        try {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
            else stopForeground(true);
        } catch (Throwable ignored) {}
        stopSelf();
    }

    @Override
    public void onDestroy() {
        running = null;
        if (h != null) h.removeCallbacksAndMessages(null);
        releaseWake();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    private void acquireWake(long ms) {
        try {
            if (wakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DeskClock:alarm");
                wakeLock.setReferenceCounted(false);
            }
            wakeLock.acquire(ms);
        } catch (Throwable ignored) {}
    }

    private void releaseWake() {
        try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Throwable ignored) {}
    }

    /* ================= 通知 ================= */

    private void createChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CH_ALARM, "鬧鈴", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("鬧鈴響時顯示，可直接停止響鈴");
        ch.setSound(null, null);            // 鈴聲由 App 自己播放
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    @SuppressWarnings("deprecation")
    private Notification build(String title, String text, boolean loop, boolean wakeScreen) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CH_ALARM)
                : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openAppIntent(this))
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setOnlyAlertOnce(true)
                .setOngoing(loop);
        if (wakeScreen) b.setFullScreenIntent(openAppIntent(this), true);   // 亮螢幕顯示時鐘（紅色閃爍）
        if (loop) {
            Intent stop = new Intent(this, AlarmService.class).setAction(ACT_STOP);
            PendingIntent stopPi = Build.VERSION.SDK_INT >= 26
                    ? PendingIntent.getForegroundService(this, 3, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)
                    : PendingIntent.getService(this, 3, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_stat_timer), "停止響鈴", stopPi).build());
        }
        return b.build();
    }

    private void goForeground(Notification n) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Throwable ignored) {}
    }

    /** 由 AlarmReceiver 叫起來響鈴 */
    static void startFire(Context c, long at) {
        Intent i = new Intent(c, AlarmService.class).setAction(ACT_FIRE).putExtra(EXTRA_AT, at);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        } catch (Throwable e) {
            scheduleNext(c);
        }
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, MODE_PRIVATE); }
}
