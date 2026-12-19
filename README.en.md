# SpatialPuzzle

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · English · [日本語](README.ja.md) · [Русский](README.ru.md)

Turn a photo or one of 14 original illustrations into a jigsaw on **PICO Space Pro · PICO OS 6**. Keep the gallery open beside the puzzle desk and play offline without an account. The interface supports English and Simplified Chinese.

![English puzzle desk rendered with Roborazzi](store/screens/real-desk-en.png)

## Try a 3×3 puzzle

1. Launch SpatialPuzzle (空间拼图) and finish or skip the tutorial. Open **Gallery** at the top right, pick a scene, choose **3×3** and select **Start puzzle**. Larger grids offer 4×4 or 5×5 pieces.
2. Look at a piece and pinch to drag it, or point the controller and hold the trigger. Release within 0.42 cell widths of a cell’s center to snap. **Only a correct placement locks.** Adjacent pieces stay separate.
3. Try dropping a piece in the wrong cell and undoing the move. Locked pieces stay put even when you undo. Pausing stops the timer and you can resume a saved game. Once every piece locks, check the gallery for your best time and fewest moves per image and difficulty.

Press `Tab` to focus the board. Use the arrow keys to choose a piece or target cell. Press `Enter` or Space once to pick up and again to place.

| Game | Aids | Windows |
| --- | --- | --- |
| `P` pause/resume · `R` restart | `H` hint for 3 seconds · `U` undo up to 50 moves · `T` cycle four reference opacity levels | `G` gallery · `Esc` go back one layer |

The gear menu controls language, theme, text size, reduced motion, sound and haptics. Import through the system photo or file picker, Android sharing or a GazeDrop folder. Copies stay in private app storage. Choosing to save the finished image exports it to `Pictures/SpatialPuzzle`. The panel app requests no internet permission. See the [privacy policy](PRIVACY.md).

## Build and verify

Use JDK 21, Android SDK Platform 35 and Build-Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root. The first build downloads dependencies. Add `--offline` once the cache is complete.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Use `app/build/outputs/apk/debug/app-debug.apk` for testing. Release APKs are unsigned by default. For local headset testing only, pass `-Pvibelab.localDebugSigning=true` to `assembleRelease`. The app targets `arm64-v8a` only and requires API 32 or later.

**Play takes place in panels.** The Kotlin MR code handles plane selection, coordinate conversion and tracking recovery. Placing the board on a physical table or wall still needs a Stage runtime. The screenshot above is a Compose render. Check window placement, pinch, controller input, sound and haptics on a headset during the 30-minute test linked below.

The code, tools, 14 illustrations and synthesized completion cue use the [MIT license](LICENSE). See [asset credits](ASSET_CREDITS.md) for eight Kenney CC0 sounds and [third-party notices](THIRD_PARTY_NOTICES.md) for geometry code and the proprietary PICO SDK.

Further reading in Chinese

[Product spec](docs/SPEC.md) · [Developer guide](docs/DEVELOPMENT.md) · [Headset checklist](docs/SOAK_CHECKLIST.md) · [Demo script](docs/ROADSHOW.md) · [Contributing](CONTRIBUTING.md)
