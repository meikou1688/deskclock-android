package com.meikou.deskclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 系統鬧鐘時間到 → 叫起 AlarmService 響鈴。
 * 開機、改時間、改時區、App 更新後 → 重新排定下一次鬧鈴（系統會清掉舊的排程）。
 */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent == null ? null : intent.getAction();
        if (AlarmService.ACT_FIRE.equals(a)) {
            AlarmService.startFire(c, intent.getLongExtra(AlarmService.EXTRA_AT, System.currentTimeMillis()));
        } else {
            AlarmService.scheduleNext(c);
        }
    }
}
