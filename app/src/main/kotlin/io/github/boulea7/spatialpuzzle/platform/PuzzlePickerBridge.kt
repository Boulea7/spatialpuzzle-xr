package io.github.boulea7.spatialpuzzle.platform

import android.net.Uri

/**
 * 三个系统图片选择器的一次性回调桥（WP5，SPEC §3.1）。
 *
 * [PuzzleActivity] 在 onCreate 注册 `PickVisualMedia(ImageOnly)`、
 * `OpenDocument`（image MIME 通配）、`OpenDocumentTree` 三个 ActivityResult
 * launcher；launcher 拿到 [Uri] 后分发给这里注册的消费者。Compose UI 通过
 * `(LocalContext.current as PuzzleActivity).pickerBridge` 注册一次性回调并调用
 * `PuzzleActivity.launchPhotoPicker()` / `launchDocumentPicker()` /
 * `launchGazeDropTree()`（与 wordspace/focusspace 的 Activity 桥同一思路）。
 *
 * 「一次性」语义：每次选择结果只投递一次；UI 在发起选择前注册回调，
 * Activity [PuzzleActivity.onDestroy] 调 [clear] 清空，避免持有已销毁的
 * Composable/控制器引用。未注册消费者时，Activity 走内置默认导入流
 * （[ImportService] + 本地化 Toast），保证分享/选择链路在任何 UI 包接入前可用。
 */
class PuzzlePickerBridge {

    /** Photo Picker（PickVisualMedia, ImageOnly）结果；用户取消时为 null。 */
    @Volatile
    var onPhotoPicked: ((Uri?) -> Unit)? = null

    /** SAF ACTION_OPEN_DOCUMENT（image MIME 通配）结果；取消时为 null。 */
    @Volatile
    var onDocumentPicked: ((Uri?) -> Unit)? = null

    /** SAF ACTION_OPEN_DOCUMENT_TREE（GazeDrop 收件箱树）结果；取消时为 null。 */
    @Volatile
    var onTreePicked: ((Uri?) -> Unit)? = null

    /** Activity 销毁时清空全部回调。 */
    fun clear() {
        onPhotoPicked = null
        onDocumentPicked = null
        onTreePicked = null
    }
}
