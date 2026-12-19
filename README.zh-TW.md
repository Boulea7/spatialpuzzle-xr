# SpatialPuzzle 空間拼圖

[简体中文](README.md) · 繁體中文 · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

在 **PICO Space Pro · PICO OS 6** 上，用自己的照片或 14 張內建插畫玩拼圖。拼圖桌和圖庫可並排開啟。遊戲可離線遊玩，無須帳號，介面提供簡體中文與英文。

![以 Roborazzi 繪製的簡體中文拼圖桌](store/screens/real-desk-zh.png)

## 從 3×3 開始

1. 啟動「空间拼图」，完成或略過教學。開啟右上角的圖庫（Gallery），挑一張插畫，選 **3×3** 並按下「開始拼圖」（Start puzzle）。也可選 4×4 或 5×5。
2. 注視拼圖片並捏合拖曳，或用控制器指向拼圖片，按住扳機拖曳。在距離格子中心 0.42 格以內放開，拼圖片就會吸附。**只有放對才會鎖定**，相鄰的拼圖片不會自行合併。
3. 試著放錯一片再復原。鎖定後就無法復原該片的操作。暫停時不計時，之後可從存檔繼續。完成後到圖庫查看各張圖片在不同難度下的最佳時間與最少步數。

按 `Tab` 將焦點移到拼圖板，用方向鍵選取拼圖片或目標格。按一次 `Enter` 或空白鍵拿起，再按一次放下。

| 遊戲 | 輔助 | 視窗 |
| --- | --- | --- |
| `P` 暫停或繼續 · `R` 重新開始 | `H` 提示 3 秒 · `U` 復原（最多 50 步） · `T` 切換四段參考圖透明度 | `G` 圖庫 · `Esc` 逐層返回 |

齒輪選單可調整語言、佈景主題、字級、減少動態效果、音效和觸覺回饋。透過系統相片或檔案選擇器、系統分享或 GazeDrop 資料夾匯入的副本會存放在應用程式的私人目錄。完成後選擇儲存整張圖片，才會匯出至 `Pictures/SpatialPuzzle`。面板版無須網路權限，詳見[隱私權說明](PRIVACY.md)。

## 建置與驗證

準備 JDK 21、Android SDK Platform 35 與 Build-Tools 35.0.0，設定 `ANDROID_HOME`。第一次建置需要下載相依套件，快取完整後可加上 `--offline`。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

在專案根目錄執行上述指令。成功後可用 `app/build/outputs/apk/debug/app-debug.apk` 測試。Release 預設未簽署，在本機測試頭戴裝置時可為 `assembleRelease` 加上 `-Pvibelab.localDebugSigning=true`。僅支援 `arm64-v8a`，最低 API 32。

**目前只能在面板上玩。** MR 的 Kotlin 程式碼可選擇平面、換算座標及處理追蹤中斷，尚無法把拼圖板放到真實桌面或牆上。上圖由 Compose 繪製。請在頭戴裝置上另行確認雙視窗位置、捏合、控制器、音效與觸覺回饋，並依清單進行 30 分鐘測試。

程式碼、工具、14 張插畫與合成的完成音效採用 [MIT](LICENSE)。8 個 Kenney CC0 音效見[素材來源](ASSET_CREDITS.md)，幾何程式碼與 SDK 見[第三方聲明](THIRD_PARTY_NOTICES.md)。

[功能規格](docs/SPEC.md) · [開發參考](docs/DEVELOPMENT.md) · [實機測試清單](docs/SOAK_CHECKLIST.md) · [展示腳本](docs/ROADSHOW.md) · [參與貢獻](CONTRIBUTING.md)
