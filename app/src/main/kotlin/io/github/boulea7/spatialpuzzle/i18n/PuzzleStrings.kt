package io.github.boulea7.spatialpuzzle.i18n

/**
 * SpatialPuzzle 运行时双语文案表（SPEC §4 第 16 项、§5.6）。
 *
 * 所有用户可见字符串都必须经过本表（或 `res/values` 与 `res/values-en`
 * 资源里的 `app_name`）；切换语言只改 [PuzzleLocale] 并重组，不重建 Activity/Stage。
 *
 * 约定：
 * - [PuzzleStrings] 是不可变数据类，带占位符的键用 lambda（占位顺序两语一致）；
 * - [PuzzleStringsBank.ZH_CN] 为默认中文（与 `res/values/` 默认资源一致），
 *   [PuzzleStringsBank.EN_US] 为英文；
 * - 后续工作包（WP2 领域键、WP6 对局 UI 等）按 SPEC §5.6 与任务卡逐键补齐，
 *   zh/en 键集合必须保持一致（I18nCompletenessTest 后续落地）。
 */
enum class PuzzleLocale(val tag: String, val displayName: String) {
    ZH_CN("zh-CN", "中文"),
    EN_US("en-US", "English"),
}

data class PuzzleStrings(
    // ---- 品牌 / 导航 ----
    val appName: String,
    val tagline: String,
    /** 语言切换按钮上显示的「目标语言」名称（中文界面显示 English，反之显示 中文）。 */
    val languageToggleLabel: String,
    val languageToggleA11y: String,
    /** W1 打开 W2 图库战绩窗的主按钮。 */
    val galleryButton: String,
    val galleryButtonA11y: String,
    /** W2 窗口标题。 */
    val galleryTitle: String,
    val gallerySubtitle: String,

    // ---- WP1 骨架占位 ----
    val deskSkeletonTitle: String,
    val deskSkeletonBody: String,
    val galleryPlaceholderBody: String,
    /** W2 占位能力行（后续包接入真实功能）。 */
    val galleryFeatureLibrary: String,
    val galleryFeatureLibraryDesc: String,
    val galleryFeatureImport: String,
    val galleryFeatureImportDesc: String,
    val galleryFeatureRecords: String,
    val galleryFeatureRecordsDesc: String,
    val skeletonBadge: String,

    // ---- WP2 领域状态机键（WP6 对局控制条/状态胶囊落地；文案按任务契约钉死） ----
    val phaseReady: String,
    val phasePlaying: String,
    val phasePaused: String,
    val phaseCompleted: String,
    val timerLabel: String,
    val movesLabel: String,
    /** 参数化进度：`已拼 {locked}/{total}` / `{locked}/{total} placed`。 */
    val piecesProgress: (locked: Int, total: Int) -> String,
    val hintButton: String,
    val undoButton: String,
    val pauseButton: String,
    val resumeButton: String,
    val restartButton: String,
    val referenceButton: String,
    val snapLocked: String,
    val pausedHint: String,

    // ---- WP3 裁剪几何（WP6 裁剪屏落地；文案按任务契约钉死） ----
    /** 裁剪屏标题。 */
    val cropTitle: String,
    /** 裁剪操作提示。 */
    val cropHint: String,
    /** 裁剪确认按钮（进入开局）。 */
    val cropConfirm: String,

    // ---- WP4 战绩 / 存档恢复 / 清除数据（W2 RecordsView 与确认卡落地） ----
    val recordsTitle: String,
    val bestTime: String,
    val bestMoves: String,
    val completedCount: String,
    val recentGames: String,
    /** 新纪录时间徽标：`新纪录 · 用时` / `New best time`。 */
    val newRecordTime: String,
    /** 新纪录步数徽标：`新纪录 · 步数` / `New best moves`。 */
    val newRecordMoves: String,
    val recordsEmpty: String,
    /** 存档损坏恢复状态条（SPEC §7.2 save_corrupt）。 */
    val saveCorrupt: String,
    val clearData: String,
    val clearDataConfirm: String,
    val clearDataDone: String,

    // ---- WP5 内置图库 14 张图片中性标题（与 assets/gallery/gallery.json 一致） ----
    val galleryTitleBricks051: String,
    val galleryTitleBricks059: String,
    val galleryTitleBricks060: String,
    val galleryTitleCarpet012: String,
    val galleryTitleFabric004: String,
    val galleryTitleDiamondplate: String,
    val galleryTitleGalaxy: String,
    val galleryTitleNebula: String,
    val galleryTitleBand: String,
    val galleryTitleDay: String,
    val galleryTitleRippleCyan: String,
    val galleryTitleWoodRings: String,
    val galleryTitlePineGrid: String,
    val galleryTitleVioletGoldOrbit: String,

    // ---- WP5 四通道本地导入（Photo Picker / SAF / 分享 / GazeDrop） ----
    val importFromPhotos: String,
    val importFromFiles: String,
    val importFromShare: String,
    val importGazedrop: String,
    val gazedropEmpty: String,
    val imageUnreadable: String,
    val pickerUnavailable: String,
    val importing: String,
    val importDone: String,
)

object PuzzleStringsBank {

    val ZH_CN: PuzzleStrings = PuzzleStrings(
        appName = "空间拼图",
        tagline = "把照片拼回房间",
        languageToggleLabel = "English",
        languageToggleA11y = "切换到 English",
        galleryButton = "图库",
        galleryButtonA11y = "打开图库与战绩窗口",
        galleryTitle = "图库与战绩",
        gallerySubtitle = "内置图片、我的照片与最佳纪录",
        deskSkeletonTitle = "拼图桌骨架已就绪",
        deskSkeletonBody = "双窗口骨架、暖纸白玻璃令牌与中英双语表已就位；拼图状态机、棋盘拖拽与图库将在后续工作包接入。",
        galleryPlaceholderBody = "此窗口将在后续工作包接入内置 CC0 图片库、系统照片选择器 / SAF 导入与按图按难度的最佳纪录。",
        galleryFeatureLibrary = "内置图片库",
        galleryFeatureLibraryDesc = "原创与 CC0 纹理、风景，共 14 张",
        galleryFeatureImport = "导入我的照片",
        galleryFeatureImportDesc = "系统照片选择器 / 文件 / 分享，仅存本机",
        galleryFeatureRecords = "最佳纪录",
        galleryFeatureRecordsDesc = "按图片与难度记录最快用时与最少步数",
        skeletonBadge = "脚手架基线 v0.1.0",

        phaseReady = "准备开始",
        phasePlaying = "进行中",
        phasePaused = "已暂停",
        phaseCompleted = "拼图完成",
        timerLabel = "用时",
        movesLabel = "步数",
        piecesProgress = { locked, total -> "已拼 $locked/$total" },
        hintButton = "提示",
        undoButton = "撤销",
        pauseButton = "暂停",
        resumeButton = "继续",
        restartButton = "重开",
        referenceButton = "参考图",
        snapLocked = "拼对了",
        pausedHint = "计时已暂停，碎片不可拖动",

        cropTitle = "调整裁剪框",
        cropHint = "拖动框体或滑块，选择正方形区域",
        cropConfirm = "开始拼图",

        recordsTitle = "图库与战绩",
        bestTime = "最佳用时",
        bestMoves = "最少步数",
        completedCount = "完成局数",
        recentGames = "最近对局",
        newRecordTime = "新纪录 · 用时",
        newRecordMoves = "新纪录 · 步数",
        recordsEmpty = "完成第一局后，最佳纪录会出现在这里",
        saveCorrupt = "存档损坏，已从备份恢复或已开新局",
        clearData = "清除全部数据",
        clearDataConfirm = "将删除存档、战绩与导入图片（设置保留），确定？",
        clearDataDone = "已清除全部数据",

        galleryTitleBricks051 = "红砖墙纹理",
        galleryTitleBricks059 = "暖褐砖墙",
        galleryTitleBricks060 = "灰调砖墙",
        galleryTitleCarpet012 = "编织地毯",
        galleryTitleFabric004 = "织物纹理",
        galleryTitleDiamondplate = "花纹钢板",
        galleryTitleGalaxy = "银河星野",
        galleryTitleNebula = "彩色星云",
        galleryTitleBand = "星带",
        galleryTitleDay = "晴空云带",
        galleryTitleRippleCyan = "青蓝波纹",
        galleryTitleWoodRings = "暖木年轮",
        galleryTitlePineGrid = "松绿方格",
        galleryTitleVioletGoldOrbit = "紫金星轨",

        importFromPhotos = "从相册选择",
        importFromFiles = "从文件选择",
        importFromShare = "从分享导入",
        importGazedrop = "从 GazeDrop 收件箱导入",
        gazedropEmpty = "GazeDrop 收件箱里还没有图片，用 GazeDrop 投一张试试",
        imageUnreadable = "这张图片无法读取，请重新选择",
        pickerUnavailable = "系统选择器未能打开，可从相册分享一张图片",
        importing = "正在导入图片…",
        importDone = "图片已加入图库",
    )

    val EN_US: PuzzleStrings = PuzzleStrings(
        appName = "SpatialPuzzle",
        tagline = "Piece your photos back into the room",
        languageToggleLabel = "中文",
        languageToggleA11y = "Switch to 中文",
        galleryButton = "Gallery",
        galleryButtonA11y = "Open the gallery and records window",
        galleryTitle = "Gallery & Records",
        gallerySubtitle = "Built-in pictures, my photos and best records",
        deskSkeletonTitle = "Puzzle desk skeleton ready",
        deskSkeletonBody = "The two-window shell, warm-paper glass tokens and the bilingual table are in place. The puzzle reducer, board dragging and gallery arrive in later packages.",
        galleryPlaceholderBody = "This window will gain the built-in CC0 library, system Photo Picker / SAF import and per-picture per-difficulty best records in later packages.",
        galleryFeatureLibrary = "Built-in library",
        galleryFeatureLibraryDesc = "Original and CC0 textures and scenes, 14 pictures",
        galleryFeatureImport = "Import my photos",
        galleryFeatureImportDesc = "Photo Picker / files / share, stored on-device only",
        galleryFeatureRecords = "Best records",
        galleryFeatureRecordsDesc = "Fastest time and fewest moves per picture and grid",
        skeletonBadge = "Scaffold baseline v0.1.0",

        phaseReady = "Ready",
        phasePlaying = "Playing",
        phasePaused = "Paused",
        phaseCompleted = "Completed",
        timerLabel = "Time",
        movesLabel = "Moves",
        piecesProgress = { locked, total -> "$locked/$total placed" },
        hintButton = "Hint",
        undoButton = "Undo",
        pauseButton = "Pause",
        resumeButton = "Resume",
        restartButton = "Restart",
        referenceButton = "Reference",
        snapLocked = "Correct",
        pausedHint = "Timer paused — pieces cannot move",

        cropTitle = "Adjust crop",
        cropHint = "Drag the frame or slider to choose a square area",
        cropConfirm = "Start puzzle",

        recordsTitle = "Gallery & Records",
        bestTime = "Best time",
        bestMoves = "Best moves",
        completedCount = "Completed",
        recentGames = "Recent games",
        newRecordTime = "New best time",
        newRecordMoves = "New best moves",
        recordsEmpty = "Complete your first puzzle and best records will appear here",
        saveCorrupt = "Save corrupted — recovered from backup or a new game started",
        clearData = "Clear all data",
        clearDataConfirm = "This deletes saves, records and imported images; settings are kept. Continue?",
        clearDataDone = "All data cleared",

        galleryTitleBricks051 = "Red Brick Wall",
        galleryTitleBricks059 = "Warm Brown Bricks",
        galleryTitleBricks060 = "Grey Bricks",
        galleryTitleCarpet012 = "Woven Carpet",
        galleryTitleFabric004 = "Fabric Weave",
        galleryTitleDiamondplate = "Diamond Plate",
        galleryTitleGalaxy = "Galaxy Field",
        galleryTitleNebula = "Color Nebula",
        galleryTitleBand = "Star Band",
        galleryTitleDay = "Day Sky",
        galleryTitleRippleCyan = "Cyan Ripples",
        galleryTitleWoodRings = "Warm Wood Rings",
        galleryTitlePineGrid = "Pine Grid",
        galleryTitleVioletGoldOrbit = "Violet Gold Orbits",

        importFromPhotos = "Choose from photos",
        importFromFiles = "Choose from files",
        importFromShare = "Import from share",
        importGazedrop = "Import from GazeDrop inbox",
        gazedropEmpty = "No images in the GazeDrop inbox yet — send one with GazeDrop",
        imageUnreadable = "This image cannot be read; please choose another",
        pickerUnavailable = "The system picker could not open; you can share an image from your gallery",
        importing = "Importing image…",
        importDone = "Image added to gallery",
    )

    /** 按语言取文案银行；未知值回退中文（默认语言）。 */
    fun forLocale(locale: PuzzleLocale): PuzzleStrings = when (locale) {
        PuzzleLocale.ZH_CN -> ZH_CN
        PuzzleLocale.EN_US -> EN_US
    }
}
