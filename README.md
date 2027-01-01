# 桌面時鐘（Android）V1.7

## 📥 下載 APK

**[⬇ 下載 DeskClock-V1.7.apk](https://github.com/meikou1688/deskclock-android/raw/main/apk/DeskClock-V1.7.apk)**　（桌面時鐘 V1.7）

1. 用手機點上面的連結下載
2. 打開檔案安裝；第一次會要求「允許安裝不明來源的應用程式」，請允許瀏覽器或檔案管理員安裝
3. 第一次開啟鬧鈴時，請允許「通知」與省電例外，關螢幕也會準時響鈴

- 需要 Android 7.0 以上；華為 HarmonyOS NEXT 不支援 APK
- 簽章 SHA-256：`80dc85326c9f51d6a53c5015449aeecb9eae13a52893395ef0de10dc204f50b1`
- APK SHA-256：`733ab6920e2d697236359c0e5c28f2e6b62eb58244418f561a00787ab66eb0fa`


## V1.7

- **隱私權政策**：「關於APP」加上隱私權政策的重點說明，按「完整的隱私權政策」會用瀏覽器打開 https://meikoulive.com/privacy/clock 。本 App 仍然沒有網路權限

## V1.6

- **全螢幕時暫停通知**：打開設定畫面的「全螢幕時暫停通知」，時鐘畫面顯示時其他 App 的通知不跳出、不響、不震動；按返回設定、切到別的 App、關螢幕或離開 App 就自動恢復。第一次打開會進入系統的「勿擾存取權」清單，請允許「桌面時鐘」後返回。來電、媒體聲音和本 App 的鈴聲照常；你在系統裡特別設成可略過勿擾的 App 仍會通知。只使用本 App 專屬的勿擾規則，不更動你原本的勿擾設定（Android 7～9 是先記下原設定，離開時還原）

## V1.5

- **平板字體放大**：平板上選擇鬧鈴時間的滾輪、「時」「分」標示與鬧鈴卡片上的時間加大，手機畫面不變
- **關於APP**：設定畫面最下面的「關於APP」可查看目前版本與歷次改版歷程

## V1.4

- 目標版本升級為 Android 16（API 36），符合 Google Play 上架規定

## V1.3

- LOGO 修正：「桌面時鐘」四個字放在白色帶子正中間（上下左右置中）；頭後面的黃色圈改成往外擴散的漸層光暈

## V1.2

- 新 LOGO：黑底、黃色鐘面圈住人物的頭，白色帶子上黑色大字「桌面／時鐘」，和倒數計時的黃色 LOGO 明顯不同

## V1.1

- 分鐘右下角加上小字秒數，每秒跳動；時、分大字的大小與位置不變，秒數也會跟著變黃、變紅閃爍

全螢幕黑底大字時鐘，直式橫式都能用。數字使用跟「倒數計時」一樣的 Anton 窄體粗黑字（垂直拉長 30%），每分鐘依實際字形精準置中。

## 功能

- **時鐘畫面**
  - 直式：小時在上、分鐘在下，中間是日期與星期（「時」「分」字標在線上、線下）
  - 橫式：大字 HH:MM，上方顯示日期與星期
  - 秒數：小字放在分鐘右下角，不擠壓時、分大字
  - 可切換 24 小時制／12 小時制（上午、下午）
  - 打開 App 直接顯示時鐘，螢幕保持常亮；第一次使用會先到「鬧鈴設定」
  - 點螢幕出現「鬧鈴設定」按鈕和下一個鬧鈴的時間，6 秒後自動收起
- **三組鬧鈴**（每天響）
  - 每組可以單獨開關、用滾輪設定時、分
  - 鈴聲：無聲／短響一聲／短響兩聲／短響三聲／短響＋長響 1.5 秒／長響 3 秒（點選可試聽）
  - 可選「持續響到點螢幕為止」（最長 3 分鐘自動停止）
- **數字變色**（三組鬧鈴都一樣，時間照常走）
  - 鬧鈴前 3 分鐘：數字變黃色閃 3 次，之後維持黃色到鬧鈴時間
  - 鬧鈴時間到：數字變紅色閃 3 次，之後回到白色
  - 兩組鬧鈴時間很接近時，下一組的「前 3 分鐘」一到就會維持黃色
  - 「無聲」鬧鈴：不響，只有變色、閃爍
- **關螢幕、App 關閉、重新開機後也會響**：鬧鈴交給 Android 系統鬧鐘（AlarmManager.setAlarmClock）準時喚醒；響鈴時跳出通知，可直接按「停止響鈴」，並會亮螢幕顯示時鐘。改時間、改時區、夏令時間都會自動重新排定。
- 第一次開啟鬧鈴時，會詢問「通知權限」與「不要因省電延後」，請都按允許。

## 相容性

| 項目 | 設定 |
|---|---|
| 最低版本 | **Android 7.0**（API 24） |
| 目標版本 | Android 16（API 36） |
| CPU 架構 | 不含原生程式碼，ARM／ARM64／x86 全部適用，也相容 16KB 記憶體分頁的新機 |
| 簽章 | v2 + v3（與倒數計時使用同一把正式簽章） |
| 品牌 | Samsung、Google Pixel、小米／紅米／POCO、OPPO、realme、vivo、ASUS、Sony、Motorola、Nothing、Sharp 等 Android 手機皆可安裝；華為／榮耀若是 EMUI 或 HarmonyOS 2–4 可安裝，**HarmonyOS NEXT（5.0 以後）不支援 APK** |
| 平板 | 7～14 吋直式、橫式、分割畫面皆已檢查，不溢出、不破圖 |

## 建置 APK

需要搭配「countdown-signing」簽章資料夾（與倒數計時共用）。

### Android Studio
1. 把 `countdown-release.jks`、`keystore.properties` 放到這個資料夾最上層
2. File → Open 開啟這個資料夾，等 Gradle 同步完成
3. Build → Generate App Bundles or APKs → Build APK(s)（或 `gradlew assembleRelease`）
4. APK：`app/build/outputs/apk/release/app-release.apk`

### GitHub Actions
1. 建立 **Private** repo，依 `GitHub-Secrets.txt` 新增 4 個 Secrets
2. 上傳這個資料夾的全部內容（包含 `.github`、`gradle`、`gradlew`）
3. Actions 跑完後下載 **deskclock-apk**

## 使用提醒

- 鈴聲走「**鬧鐘音量**」，就算媒體音量轉小或開靜音模式也會響；在 App 內按音量鍵就是調整鬧鐘音量
- 鬧鈴前 3 分鐘的黃色、時間到的紅色閃爍，要在時鐘畫面上才看得到；鈴聲則不論畫面在哪都會響
- 小米、OPPO、vivo 等省電較積極的手機，請在系統設定把「桌面時鐘」的電池設為「不限制」，並允許自動啟動

## 檔案結構

- `app/src/main/assets/index.html`：時鐘畫面、鬧鈴設定、變色規則
- `app/src/main/java/.../AlarmService.java`：鬧鈴排程（系統鬧鐘）、響鈴、通知
- `app/src/main/java/.../AlarmReceiver.java`：鬧鈴時間到、開機／改時間後重新排定
- `app/src/main/java/.../MainActivity.java`：全螢幕、螢幕常亮、返回鍵、瀏海安全距離、WebView 當機自動復原
- `app/src/main/java/.../BellPlayer.java`、`BellSynth.java`：鈴聲合成與鬧鐘通道播放、震動
- `app/src/main/java/.../QuietMode.java`：全螢幕執行時暫停其他 App 的通知（勿擾）
- `app/src/main/assets/licenses/`：Anton、Noto Sans CJK 字型授權（SIL OFL 1.1，可免費商用）
