package io.github.boulea7.spatialpuzzle.platform

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.data.GalleryUserIndexStore
import io.github.boulea7.spatialpuzzle.data.ImportOutcome
import io.github.boulea7.spatialpuzzle.data.ImportService
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import java.io.File

/**
 * Spatial 入口 Activity（PICO Spatial SDK 6.3.4 [SpatialLaunchActivity]，
 * 实为 FragmentActivity 子类）。Manifest 声明全 configChanges + singleTask，
 * 配置变化不重建（SPEC §4 第 11 项）。
 *
 * WP5 图片入口（SPEC §3.1）：
 * - 注册 Photo Picker（[ActivityResultContracts.PickVisualMedia]，ImageOnly）、
 *   SAF 文件选择（[ActivityResultContracts.OpenDocument]，image MIME 通配）、
 *   GazeDrop 目录树（[ActivityResultContracts.OpenDocumentTree]）三个 launcher，
 *   结果经 [pickerBridge] 投递给 Compose UI；无 UI 消费者时走 [ImportService]
 *   默认导入流（私有副本 + gallery-user.json 索引 + 本地化 Toast）；
 * - Manifest 给本 Activity 加 `ACTION_SEND` + image MIME 通配 intent-filter，
 *   [onCreate]/[onNewIntent] 把分享 URI 送入同一导入流。
 *
 * 返回键统一走 Android 13+ [OnBackInvokedCallback]（系统返回手势 / 手柄 B /
 * Esc 在 Spatial 输入链中汇入同一通道）。WP6 起接入 PuzzleController
 * BackRouter（完成卡/确认卡/设置/引导/W2 逐层关闭，根未消费时 finish）。
 */
class PuzzleActivity : SpatialLaunchActivity() {

    /** UI 注册的一次性选择回调桥（WP7 图库窗使用）。 */
    val pickerBridge: PuzzlePickerBridge = PuzzlePickerBridge()

    private var backCallback: OnBackInvokedCallback? = null

    private val importService: ImportService by lazy {
        val indexFile = File(filesDir, "spatialpuzzle/gallery-user.json")
        ImportService(
            appContext = applicationContext,
            userIndex = GalleryUserIndexStore(indexFile),
        )
    }

    private lateinit var photoPickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var documentPickerLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var treePickerLauncher: ActivityResultLauncher<Uri?>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        registerPickers()
        registerBackCallback()

        // 从系统相册/文件/其他 App「分享到空间拼图」进入（singleTask 下首次 onCreate）。
        handleShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // singleTask：Activity 已存在时的新分享 Intent。
        handleShareIntent(intent)
    }

    // ------------------------------------------------------------- pickers

    private fun registerPickers() {
        photoPickerLauncher = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            val consumer = pickerBridge.onPhotoPicked
            if (consumer != null) consumer.invoke(uri)
            else if (uri != null) importImage(uri, ImportService.SOURCE_PHOTO_PICKER)
        }

        documentPickerLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            val consumer = pickerBridge.onDocumentPicked
            if (consumer != null) consumer.invoke(uri)
            else if (uri != null) importImage(uri, ImportService.SOURCE_SAF_DOCUMENT)
        }

        treePickerLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree(),
        ) { treeUri ->
            pickerBridge.onTreePicked?.invoke(treeUri)
        }
    }

    /** Photo Picker（Android 13+ 系统选择器；低版本由 AndroidX 回退），无需权限。 */
    fun launchPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        } catch (_: Throwable) {
            showToast(strings().pickerUnavailable)
        }
    }

    /** SAF 文件选择（image MIME 通配；可访问 U 盘/文档提供方）。 */
    fun launchDocumentPicker() {
        try {
            documentPickerLauncher.launch(arrayOf("image/*"))
        } catch (_: Throwable) {
            showToast(strings().pickerUnavailable)
        }
    }

    /** SAF 目录树选择（GazeDrop 收件箱 Downloads/GazeDrop）。 */
    fun launchGazeDropTree() {
        try {
            treePickerLauncher.launch(null)
        } catch (_: Throwable) {
            showToast(strings().pickerUnavailable)
        }
    }

    // ------------------------------------------------------------- share/import

    /** 处理 ACTION_SEND 的 image 类型分享 URI，走与选择器相同的导入流。 */
    private fun handleShareIntent(intent: Intent?) {
        if (intent == null || Intent.ACTION_SEND != intent.action) return
        val type = intent.type ?: return
        if (!type.startsWith("image/", ignoreCase = true)) return
        val uri = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_STREAM,
            Uri::class.java,
        ) ?: return
        importImage(uri, ImportService.SOURCE_SHARE)
    }

    /**
     * 经 [ImportService] 异步导入；先给「正在导入」反馈，完成后按结果给
     * 双语 Toast。WP6 控制器接入后，UI 内导入改走控制器 StateFlow toast；
     * 这里服务于系统分享与无 UI 消费者的 launcher 默认路径。
     */
    fun importImage(uri: Uri, sourceDescription: String) {
        showToast(strings().importing)
        importService.importUriAsync(uri, sourceDescription) { outcome ->
            runOnUiThread {
                val s = strings()
                val text = when (outcome) {
                    is ImportOutcome.Success -> s.importDone
                    is ImportOutcome.Failure -> s.imageUnreadable
                }
                showToast(text)
            }
        }
    }

    /** 当前设置语言对应的双语文案（Toast 等平台反馈用；Compose 内走控制器 state）。 */
    private fun strings() = when (SettingsPrefs(this).load().locale) {
        LocaleTag.EN_US -> PuzzleStringsBank.EN_US
        LocaleTag.ZH_CN -> PuzzleStringsBank.ZH_CN
    }

    private fun showToast(text: String) {
        runCatching { Toast.makeText(this, text, Toast.LENGTH_LONG).show() }
    }

    // ------------------------------------------------------------- back

    private fun registerBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val callback = OnBackInvokedCallback {
            // WP6 返回优先级路由（SPEC §5.5）：完成卡 → 确认卡 → 设置 → 引导 →
            // W2 图库窗 → 根层未消费时 finish（Spatial 宿主保留窗口状态）。
            val handled = if (PuzzleController.isSharedInitialized) {
                runCatching { PuzzleController.shared.handleBack() }.getOrDefault(false)
            } else {
                false
            }
            if (!handled) finish()
        }
        backCallback = callback
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            callback,
        )
    }

    override fun onDestroy() {
        pickerBridge.clear()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { callback ->
                try {
                    onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
                } catch (_: Throwable) {
                    // dispatcher 可能已分离。
                }
            }
            backCallback = null
        }
        super.onDestroy()
    }
}
