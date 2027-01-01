package com.meikou.deskclock;

import android.content.Intent;
import android.net.Uri;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.webkit.JavascriptInterface;

/**
 * 網頁畫面（assets/index.html）呼叫原生功能的介面：window.AndroidBell
 *  - play / loop / stop：試聽鈴聲
 *  - setAlarms：儲存三組鬧鈴，交給系統鬧鐘（關螢幕、App 關閉也會響）
 *  - stopRing / state：停止響鈴、查詢是否正在響
 */
public class Bridge {

    private final MainActivity act;
    private final View hapticView;

    Bridge(MainActivity act, View hapticView) {
        this.act = act;
        this.hapticView = hapticView;
    }

    /* ---------- 試聽 ---------- */
    @JavascriptInterface public void play(String id) { BellPlayer.get(act).preview(id); }
    @JavascriptInterface public void loop(String id) { BellPlayer.get(act).loop(id); }
    @JavascriptInterface public void stop() { if (!AlarmService.isRinging(act)) BellPlayer.get(act).stop(); }

    /** 滾輪每跳一格的觸感回饋 */
    @JavascriptInterface public void tick() {
        hapticView.post(() -> {
            try { hapticView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); } catch (Throwable ignored) {}
        });
    }

    /* ---------- 鬧鈴 ---------- */
    @JavascriptInterface public void setAlarms(String json) {
        AlarmService.apply(act, json);
        if (json.contains("\"on\":true")) act.runOnUiThread(act::askPermissionsOnce);
    }

    @JavascriptInterface public void stopRing() {
        AlarmService.stopRing(act);
        act.runOnUiThread(() -> act.setShowOnLock(false));
    }

    @JavascriptInterface public String state() { return AlarmService.stateJson(act); }

    /* ---------- 全螢幕執行時暫停通知 ---------- */
    /** 頁面進入（true）／離開（false）全螢幕執行 */
    @JavascriptInterface public void fullscreen(boolean on) { act.runOnUiThread(() -> act.setPageFull(on)); }
    @JavascriptInterface public void setQuiet(boolean on) { act.runOnUiThread(() -> act.setQuietWanted(on)); }
    @JavascriptInterface public boolean quietGranted() { return QuietMode.isGranted(act); }
    /** 開關已打開，而且系統也允許勿擾存取 */
    @JavascriptInterface public boolean quietOn() { return QuietMode.isWanted(act) && QuietMode.isGranted(act); }

    /* ---------- 隱私權政策 ---------- */
    /** 用瀏覽器打開隱私權政策。網址固定寫在這裡，網頁不能指定別的網址；本 App 自己仍然沒有網路權限 */
    @JavascriptInterface public void openPrivacy() {
        act.runOnUiThread(() -> {
            try { act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://meikoulive.com/privacy/clock"))); } catch (Throwable ignored) {}
        });
    }
}
