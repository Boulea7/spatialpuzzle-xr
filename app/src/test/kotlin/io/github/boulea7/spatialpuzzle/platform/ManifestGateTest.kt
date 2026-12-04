package io.github.boulea7.spatialpuzzle.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * WP10 面板切片 Manifest 门禁（仿 focusspace ManifestGateTest，任务 WP10 契约）。
 *
 * 解析 `app/src/main/AndroidManifest.xml`（DOM，不依赖 Robolectric）并在
 * merged manifest 已由构建生成时额外校验合并产物：
 * - 面板切片**零真实 uses-permission**：源 Manifest 中唯一的 uses-permission
 *   是对 androidx.core 合并节点的 `tools:node="remove"` 移除指令；合并产物
 *   中 uses-permission 节点数为 0；
 * - 无 INTERNET / CAMERA / RECORD_AUDIO / 存储 / POST_NOTIFICATIONS /
 *   EYE / HAND 等权限；
 * - allowBackup=false、Activity 全 configChanges、singleTask、MAIN/LAUNCHER、
 *   MainPlanarWindow 1280x860dp 元数据、experimental=1、R1001 三层图标 meta。
 */
class ManifestGateTest {

    private val repoRoot: File by lazy { locateRepoRoot() }
    private val manifestFile: File = File(repoRoot, "app/src/main/AndroidManifest.xml")

    private val manifestDoc: Document by lazy { parseXml(manifestFile) }
    private val manifestText: String by lazy { manifestFile.readText(Charsets.UTF_8) }

    @Test
    fun sourceManifestExistsAndParses() {
        assertTrue("AndroidManifest.xml must exist at ${manifestFile.absolutePath}", manifestFile.isFile)
        assertEquals("manifest", manifestDoc.documentElement.tagName)
    }

    @Test
    fun panelSliceDeclaresNoRealUsesPermission() {
        val usesPermissions = manifestDoc.getElementsByTagName("uses-permission")
        // 源 Manifest 允许且仅允许一个 tools:node="remove" 移除节点。
        assertTrue("expected at least the DYNAMIC_RECEIVER removal node", usesPermissions.length >= 1)
        forEachElement(usesPermissions) { node ->
            val name = node.attr("android:name")
            val toolsNode = node.attr("tools:node")
            assertEquals(
                "source <uses-permission> must be a tools:node=remove directive, got name=$name tools:node=$toolsNode",
                "remove",
                toolsNode,
            )
            assertTrue("removal target must be the DYNAMIC_RECEIVER signature permission, got $name",
                name.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"))
        }

        // 合并产物（assembleDebug/testDebugUnitTest 后存在）必须零 uses-permission。
        val merged = locateMergedManifest()
        if (merged != null) {
            val mergedDoc = parseXml(merged)
            val mergedUses = mergedDoc.getElementsByTagName("uses-permission")
            assertEquals(
                "merged manifest must ship zero uses-permission nodes, but found ${mergedUses.length}",
                0,
                mergedUses.length,
            )
        }
    }

    @Test
    fun forbiddenPermissionsAreAbsent() {
        val forbidden = listOf(
            "android.permission.INTERNET",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.VIBRATE",
            "android.permission.EYE_TRACKING",
            "android.permission.HAND_TRACKING",
            "com.picovr.permission.EYE_TRACKING",
            "com.picovr.permission.HAND_TRACKING",
        )
        forbidden.forEach { perm ->
            assertFalse("forbidden permission must not be declared: $perm", manifestText.contains(perm))
        }
        // 源 Manifest 中唯一的 uses-permission 是 tools:node=remove 移除指令
        // （见 panelSliceDeclaresNoRealUsesPermission），不存在真实权限声明。
    }

    @Test
    fun applicationDisablesBackupAndWiresApplicationClass() {
        val application = manifestDoc.getElementsByTagName("application").item(0) as Element
        assertEquals("false", application.attr("android:allowBackup"))
        assertEquals(".PuzzleApplication", application.attr("android:name"))
        assertEquals("true", application.attr("android:enableOnBackInvokedCallback"))
    }

    @Test
    fun mainActivityHasFullConfigChangesSingleTaskAndLauncher() {
        val activity = findActivity(".platform.PuzzleActivity")
        assertNotNull("PuzzleActivity must be declared", activity)
        val configChanges = activity!!.attr("android:configChanges")
        listOf(
            "screenSize", "smallestScreenSize", "screenLayout", "orientation",
            "density", "uiMode", "keyboardHidden", "navigation", "keyboard",
        ).forEach { token ->
            assertTrue("configChanges must include $token (was: $configChanges)", configChanges.contains(token))
        }
        assertEquals("singleTask", activity.attr("android:launchMode"))
        assertEquals("true", activity.attr("android:exported"))

        val intentFilters = activity.getElementsByTagName("intent-filter")
        var hasMain = false
        var hasLauncher = false
        forEachElement(intentFilters) { filter ->
            val actions = filter.getElementsByTagName("action")
            val categories = filter.getElementsByTagName("category")
            forEachElement(actions) { action ->
                if (action.attr("android:name") == "android.intent.action.MAIN") hasMain = true
            }
            forEachElement(categories) { category ->
                if (category.attr("android:name") == "android.intent.category.LAUNCHER") hasLauncher = true
            }
        }
        assertTrue("MAIN action intent-filter required", hasMain)
        assertTrue("LAUNCHER category intent-filter required", hasLauncher)
    }

    @Test
    fun mainPlanarWindowMetadataIs1280x860() {
        val activity = findActivity(".platform.PuzzleActivity")!!
        val meta = metaDataMap(activity)
        assertEquals("MainPlanarWindow", meta["pico.spatial.windowcontainer.id"])
        assertEquals("1", meta["pico.spatial.windowcontainer.style"]) // Form.Planar
        assertEquals("1280x860", meta["pico.spatial.windowcontainer.defaultsize"])
        assertEquals("dp", meta["pico.spatial.windowcontainer.defaultsize.unit"])
        assertEquals("1", meta["pico.spatial.windowcontainer.materialbackground"])
    }

    @Test
    fun experimentalApiAndR1001IconMetadataPresent() {
        val application = manifestDoc.getElementsByTagName("application").item(0) as Element
        val meta = metaDataMap(application)
        assertEquals("1", meta["pico.spatial.use_experimental_api"])
        assertEquals("@array/icon_3d_list", meta["icon.3d.list"])
        assertEquals("@array/icon_sdf_list", meta["icon.sdf.list"])

        val arraysXml = File(repoRoot, "app/src/main/res/values/drawables_3d.xml").readText(Charsets.UTF_8)
        assertTrue("drawables_3d.xml must define icon_3d_list", arraysXml.contains("name=\"icon_3d_list\""))
        assertTrue("drawables_3d.xml must define icon_sdf_list", arraysXml.contains("name=\"icon_sdf_list\""))
        // R1001 三层栈：每层 3 个 item（front/mid/back + SDF 对应）。
        val icon3dItems = Regex("""<array name="icon_3d_list">(.*?)</array>""", RegexOption.DOT_MATCHES_ALL)
            .find(arraysXml)?.groupValues?.get(1)?.let { body -> Regex("<item>").findAll(body).count() } ?: 0
        assertEquals("icon_3d_list must list 3 layers", 3, icon3dItems)
    }

    @Test
    fun headTrackingFeatureRemainsOptional() {
        val features = manifestDoc.getElementsByTagName("uses-feature")
        var found = false
        forEachElement(features) { feature ->
            if (feature.attr("android:name") == "android.hardware.vr.headtracking") {
                found = true
                assertEquals("false", feature.attr("android:required"))
            }
        }
        assertTrue("optional vr.headtracking uses-feature expected", found)
    }

    // ------------------------------------------------------------- helpers

    private fun findActivity(name: String): Element? {
        val activities = manifestDoc.getElementsByTagName("activity")
        var result: Element? = null
        forEachElement(activities) { activity ->
            if (activity.attr("android:name") == name) result = activity
        }
        return result
    }

    private fun metaDataMap(parent: Element): Map<String, String> {
        val map = HashMap<String, String>()
        val metas = parent.getElementsByTagName("meta-data")
        forEachElement(metas) { meta ->
            // R1001 图标 meta 用 android:resource 引用数组；其余 meta 用 android:value。
            val value = meta.attr("android:value").ifEmpty { meta.attr("android:resource") }
            map[meta.attr("android:name")] = value
        }
        return map
    }

    private fun locateMergedManifest(): File? {
        val candidates = listOf(
            File(repoRoot, "app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"),
            File(repoRoot, "app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml"),
            File("build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"),
        )
        return candidates.firstOrNull { it.isFile }
    }

    private fun parseXml(file: File): Document {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        factory.isValidating = false
        return factory.newDocumentBuilder().parse(file)
    }

    private fun forEachElement(list: NodeList, action: (Element) -> Unit) {
        for (i in 0 until list.length) {
            val node = list.item(i)
            if (node is Element) action(node)
        }
    }

    private fun Element.attr(name: String): String = getAttribute(name)

    private fun locateRepoRoot(): File {
        val userDir = File(System.getProperty("user.dir", "."))
        val candidates = listOf(
            File(".").canonicalFile,
            userDir,
            userDir.parentFile,
            File("../").canonicalFile,
        )
        return candidates.firstOrNull { candidate ->
            File(candidate, "app/src/main/AndroidManifest.xml").isFile
        } ?: error(
            "Cannot locate repo root with app/src/main/AndroidManifest.xml; user.dir=${userDir.absolutePath}",
        )
    }
}
