package io.github.boulea7.spatialpuzzle.i18n

/**
 * SpatialPuzzle 运行时双语文案表（SPEC §4 第 16 项、§5.6）。
 *
 * 所有用户可见字符串都必须经过本表（或 `res/values` 与 `res/values-en`
 * 资源里的 `app_name`）；切换语言只改 [PuzzleLocale] 并重组，不重建
 * Activity/Stage（WP6 PuzzleController.setLocale 即时换 strings）。
 *
 * 约定：
 * - [PuzzleStrings] 是不可变数据类，带占位符的键用 lambda（占位顺序两语一致）；
 *   新增 String 字段必须同时在 [PuzzleStringsBank.ZH_CN] 与
 *   [PuzzleStringsBank.EN_US] 构造（缺键即编译错误），并由
 *   `I18nCompletenessTest` 钉死非空、键数与「main 源码无表外 CJK 字面量」；
 * - [PuzzleStringsBank.ZH_CN] 为默认中文（与 `res/values/` 默认资源一致），
 *   [PuzzleStringsBank.EN_US] 为英文；
 * - 键组覆盖 WP2 领域状态机、WP3 裁剪、WP4 战绩/数据、WP5 图库与导入、
 *   WP6 品牌顶栏/难度/控制条/语义/引导/主题设置，以及 WP7/WP8/WP9 的
 *   完成卡、确认框、W2 图库战绩窗、设置小节、关于/法律、空错态与 MR 预留键。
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
    /** 设置内语言分段的两个母语名称（两语银行取值相同）。 */
    val languageNameZh: String,
    val languageNameEn: String,
    /** W1 打开 W2 图库战绩窗的主按钮。 */
    val galleryButton: String,
    val galleryButtonA11y: String,
    /** W2 窗口标题。 */
    val galleryTitle: String,
    val gallerySubtitle: String,

    // ---- WP1 骨架占位（WP7 真实界面替换后部分键保留给空态/徽标） ----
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

    // ---- WP3 裁剪几何（裁剪屏落地；文案按任务契约钉死） ----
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
    val galleryTitleSunsetMountains: String,
    val galleryTitleNightCity: String,
    val galleryTitleOceanLighthouse: String,
    val galleryTitleForestFox: String,
    val galleryTitleDesertCactus: String,
    val galleryTitleSpacePlanets: String,
    val galleryTitleMandala: String,
    val galleryTitleKoiPond: String,
    val galleryTitleBalloons: String,
    val galleryTitleSnowCabin: String,
    val galleryTitleColorField: String,
    val galleryTitleFlowerMeadow: String,
    val galleryTitleGingerCat: String,
    val galleryTitleLittleRobot: String,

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
    /** 图库内「从分享导入」入口的操作指引（分享 Intent 由系统分享菜单进入本应用）。 */
    val importShareHint: String,

    // ---- WP6 难度分段 ----
    val difficultySection: String,
    val difficultyEasy: String,
    val difficultyNormal: String,
    val difficultyHard: String,
    val gridLabel: String,

    // ---- WP6 控制条 / 语义 / 无障碍 ----
    val hintA11y: String,
    val undoA11y: String,
    val pauseA11y: String,
    val resumeA11y: String,
    val restartA11y: String,
    val referenceA11y: String,
    val a11yBoard: String,
    val a11yTray: String,
    val a11yTimer: String,
    val a11yProgress: String,
    val a11yClose: String,
    val a11yOpenSettings: String,
    val a11yDifficulty: String,
    val a11yHintTarget: String,
    val a11yLocked: String,
    val pieceStatusTray: String,
    val pieceStatusBoard: String,
    val pieceStatusLocked: String,
    val pieceStatusWrong: String,
    /**
     * 碎片语义描述（SPEC §4 第 17 项）：参数为目标行、目标列（0 基）、
     * 当前行、当前列（-1 表示在托盘/散片）、已本地化状态短语。
     */
    val pieceDesc: (targetRow: Int, targetCol: Int, currentRow: Int, currentCol: Int, status: String) -> String,

    // ---- WP6 三步引导 ----
    val onboardingTitle1: String,
    val onboardingBody1: String,
    val onboardingTitle2: String,
    val onboardingBody2: String,
    val onboardingTitle3: String,
    val onboardingBody3: String,
    val onboardingNext: String,
    val onboardingStart: String,
    val onboardingSkip: String,
    val onboardingGotIt: String,
    /** WP7 S0 首启一行可关闭提示条（WP8 三步卡落地前的轻量引导）。 */
    val onboardingHint: String,

    // ---- WP7 W1 对局台补充键 ----
    /** 参考图四态循环标签（对应 ghostOpacity 0 / 0.15 / 0.25 / 0.35）。 */
    val referenceOff: String,
    val referenceLow: String,
    val referenceMid: String,
    val referenceHigh: String,
    /** 暂停覆盖卡标题。 */
    val pauseTitle: String,
    /** 按下提示后给出的可执行说明（SPEC §5.6 hint_used）。 */
    val hintUsed: String,
    /** 顶栏设置按钮的文字标签（图标按钮同时带 contentDescription）。 */
    val settingsButton: String,
    /** 无对局（首次启动且尚未选图）时 W1 的空态卡。 */
    val deskNoGameTitle: String,
    val deskNoGameBody: String,
    /** 裁剪屏滑块的无障碍标签。 */
    val cropSliderA11y: String,
    /** 裁剪框的无障碍描述。 */
    val cropFrameA11y: String,

    // ---- WP7 完成卡 ----
    val completeCardTitle: String,
    val completeSaveImage: String,
    val completeSaveOk: String,
    val completeSaveFailed: String,
    val completePlayAgain: String,
    val completeChangeImage: String,
    val completeNewRecord: String,
    val completeViewRecords: String,
    val completeDifficultyLabel: String,
    /** 完成统计参数化：(用时 mm:ss 文本, 步数, 提示次数)。 */
    val completeStats: (timeText: String, moves: Int, hints: Int) -> String,

    // ---- WP7 确认框 ----
    val confirmNewGameTitle: String,
    val confirmNewGameBody: String,
    val confirmRestartTitle: String,
    val confirmRestartBody: String,
    val confirmSameSeed: String,
    val confirmNewSeed: String,
    val confirmCancel: String,
    val confirmConfirm: String,
    val confirmDelete: String,

    // ---- WP7 W2 图库战绩窗 ----
    val gallerySectionBuiltin: String,
    val gallerySectionUser: String,
    val galleryUserEmpty: String,
    val galleryImportSection: String,
    val galleryStartPuzzle: String,
    val galleryChooseDifficulty: String,
    val galleryBestByGrid: String,
    val galleryNoBest: String,
    /** 图库卡片上每难度最佳标记：参数为 (n, mm:ss 文本, 最少步数)，如「4×4 04:12 · 21 步」。 */
    val galleryBestMark: (n: Int, timeText: String, moves: Int) -> String,
    val galleryDeleteUser: String,
    val galleryDeleteConfirm: String,
    /** 用户图片删除成功后的 Toast。 */
    val galleryDeleteDone: String,
    val galleryRecordsSection: String,

    // ---- WP7 设置 Subwindow 全部小节 ----
    val settingsTitle: String,
    val settingsSectionLanguage: String,
    val settingsSectionAppearance: String,
    val settingsSectionFeedback: String,
    val settingsSectionGameplay: String,
    val settingsSectionData: String,
    val settingsSectionAbout: String,
    val settingsThemeLight: String,
    val settingsThemeDark: String,
    val settingsThemeHighContrast: String,
    val settingsTextScale: String,
    val settingsTextScaleStandard: String,
    val settingsTextScaleLarge: String,
    val settingsTextScaleXLarge: String,
    val settingsReduceMotion: String,
    val settingsHaptics: String,
    val settingsSound: String,
    val settingsVolume: String,
    val settingsEdgeStyle: String,
    val edgeJigsaw: String,
    val edgeSquare: String,
    val settingsGhostOpacity: String,
    val settingsMrPieceSize: String,
    val settingsAbout: String,
    val settingsLicense: String,
    val settingsPrivacy: String,
    val settingsCredits: String,
    val settingsVersion: String,
    val settingsClose: String,
    val settingsOn: String,
    val settingsOff: String,

    // ---- 通用空错态 / 操作 ----
    val stateLoading: String,
    val retry: String,
    val back: String,
    val ok: String,
    val errorGeneric: String,
    val toastDismissA11y: String,

    // ---- WP9 MR 房间模式预留键（纯 Kotlin 平面逻辑已在 WP5 之外；真机 Stage 后续包） ----
    val planeWaiting: String,
    val planeNone: String,
    val planeLost: String,
    val permSpatialNeeded: String,
    val mrPlaneDesk: String,
    val mrPlaneWall: String,
    val mrNextPiece: String,
    val mrGather: String,
    val mrExit: String,
    val mrEntry: String,
    val mrHudTitle: String,
    val mrPlaneCount: String,
    val mrRecovering: String,
    val mrBackToPanel: String,
    val mrGatherConfirm: String,
    val mrPermissionGrant: String,
) {
    /** 按图片 id 取当前语言的内置图标题（14 张原创场景；记录快照同时保存中英两份）。 */
    fun galleryImageTitle(id: String): String = when (id) {
        "sunset-mountains" -> galleryTitleSunsetMountains
        "night-city" -> galleryTitleNightCity
        "ocean-lighthouse" -> galleryTitleOceanLighthouse
        "forest-fox" -> galleryTitleForestFox
        "desert-cactus" -> galleryTitleDesertCactus
        "space-planets" -> galleryTitleSpacePlanets
        "mandala" -> galleryTitleMandala
        "koi-pond" -> galleryTitleKoiPond
        "balloons" -> galleryTitleBalloons
        "snow-cabin" -> galleryTitleSnowCabin
        "color-field" -> galleryTitleColorField
        "flower-meadow" -> galleryTitleFlowerMeadow
        "ginger-cat" -> galleryTitleGingerCat
        "little-robot" -> galleryTitleLittleRobot
        else -> appName
    }
}

object PuzzleStringsBank {

    val ZH_CN: PuzzleStrings = PuzzleStrings(
        appName = "空间拼图",
        tagline = "把照片拼回房间",
        languageToggleLabel = "English",
        languageToggleA11y = "切换到 English",
        languageNameZh = "中文",
        languageNameEn = "English",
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

        galleryTitleSunsetMountains = "日落群山",
        galleryTitleNightCity = "夜城灯火",
        galleryTitleOceanLighthouse = "海港灯塔",
        galleryTitleForestFox = "林间狐狸",
        galleryTitleDesertCactus = "沙漠星夜",
        galleryTitleSpacePlanets = "星际行星",
        galleryTitleMandala = "几何曼陀罗",
        galleryTitleKoiPond = "锦鲤池塘",
        galleryTitleBalloons = "热气球田野",
        galleryTitleSnowCabin = "雪夜小屋",
        galleryTitleColorField = "抽象色场",
        galleryTitleFlowerMeadow = "繁花野地",
        galleryTitleGingerCat = "橘猫",
        galleryTitleLittleRobot = "小机器人",

        importFromPhotos = "从相册选择",
        importFromFiles = "从文件选择",
        importFromShare = "从分享导入",
        importGazedrop = "从 GazeDrop 收件箱导入",
        gazedropEmpty = "GazeDrop 收件箱里还没有图片，用 GazeDrop 投一张试试",
        imageUnreadable = "这张图片无法读取，请重新选择",
        pickerUnavailable = "系统选择器未能打开，可从相册分享一张图片",
        importing = "正在导入图片…",
        importDone = "图片已加入图库",
        importShareHint = "在系统相册或文件中打开图片，点「分享」并选择空间拼图",

        difficultySection = "难度",
        difficultyEasy = "轻松 · 3×3",
        difficultyNormal = "标准 · 4×4",
        difficultyHard = "挑战 · 5×5",
        gridLabel = "网格",

        hintA11y = "提示一块未拼好的碎片及其目标格",
        undoA11y = "撤销最近一次错误放置",
        pauseA11y = "暂停计时并冻结碎片",
        resumeA11y = "继续计时",
        restartA11y = "重新开始本局",
        referenceA11y = "切换参考图透明度",
        a11yBoard = "拼图棋盘",
        a11yTray = "拼片托盘",
        a11yTimer = "计时",
        a11yProgress = "拼合进度",
        a11yClose = "关闭",
        a11yOpenSettings = "打开设置",
        a11yDifficulty = "选择难度网格",
        a11yHintTarget = "提示的目标格",
        a11yLocked = "已锁定",
        pieceStatusTray = "在托盘",
        pieceStatusBoard = "在棋盘上",
        pieceStatusLocked = "已拼对锁定",
        pieceStatusWrong = "位置不对",
        pieceDesc = { targetRow, targetCol, _currentRow, _currentCol, status ->
            "拼图块：目标第 ${targetRow + 1} 行第 ${targetCol + 1} 列，$status"
        },

        onboardingTitle1 = "选图与难度",
        onboardingBody1 = "从 14 张原创场景图（日落群山、夜城灯火、林间狐狸、小机器人等）或你自己的照片开始，选择 3×3、4×4 或 5×5。",
        onboardingTitle2 = "抓取与吸附",
        onboardingBody2 = "注视或指向碎片会高亮；捏合或按住拖动，靠近格位会自动吸附。",
        onboardingTitle3 = "反馈与完成",
        onboardingBody3 = "拼对会锁定并播放音效与触觉；用提示和参考图辅助，完成后可保存整图。",
        onboardingNext = "下一步",
        onboardingStart = "开始拼图",
        onboardingSkip = "跳过引导",
        onboardingGotIt = "知道了",
        onboardingHint = "拖动碎片靠近格位会自动吸附，拼对即锁定；点右上角可打开图库与设置。",

        referenceOff = "参考图 关",
        referenceLow = "参考图 淡",
        referenceMid = "参考图 中",
        referenceHigh = "参考图 浓",
        pauseTitle = "已暂停",
        hintUsed = "提示：橙色高亮的碎片与目标格是一对，3 秒后消失。",
        settingsButton = "设置",
        deskNoGameTitle = "从图库选一张照片开始",
        deskNoGameBody = "打开图库，选择 14 张内置原创 / CC0 图片或导入自己的照片，再选 3×3、4×4 或 5×5。",
        cropSliderA11y = "裁剪框大小滑块",
        cropFrameA11y = "正方形裁剪框，可拖动调整位置",

        completeCardTitle = "拼图完成！",
        completeSaveImage = "保存完成图",
        completeSaveOk = "完成图已保存到相册 Pictures/SpatialPuzzle",
        completeSaveFailed = "保存失败，请重试",
        completePlayAgain = "再拼一张",
        completeChangeImage = "换张图",
        completeNewRecord = "新纪录！",
        completeViewRecords = "查看战绩",
        completeDifficultyLabel = "难度",
        completeStats = { timeText, moves, hints -> "用时 $timeText · $moves 步 · 提示 $hints 次" },

        confirmNewGameTitle = "开始新拼图？",
        confirmNewGameBody = "当前进度已自动保存",
        confirmRestartTitle = "重新开始？",
        confirmRestartBody = "重新开始？当前进度会被清除，最佳纪录保留。",
        confirmSameSeed = "同种子重拼",
        confirmNewSeed = "换个散法",
        confirmCancel = "取消",
        confirmConfirm = "确定",
        confirmDelete = "删除",

        gallerySectionBuiltin = "内置图库",
        gallerySectionUser = "我的照片",
        galleryUserEmpty = "还没有导入照片；用下方入口从相册、文件、分享或 GazeDrop 加入。",
        galleryImportSection = "导入图片",
        galleryStartPuzzle = "开始拼图",
        galleryChooseDifficulty = "选择难度",
        galleryBestByGrid = "各难度最佳",
        galleryNoBest = "暂无纪录",
        galleryBestMark = { n, timeText, moves -> "$n×$n  $timeText · $moves 步" },
        galleryDeleteUser = "删除这张图",
        galleryDeleteConfirm = "从图库删除这张导入图？应用内私有副本将被删除。",
        galleryDeleteDone = "已删除这张图片",
        galleryRecordsSection = "战绩",

        settingsTitle = "设置",
        settingsSectionLanguage = "语言",
        settingsSectionAppearance = "外观与无障碍",
        settingsSectionFeedback = "音效与触觉",
        settingsSectionGameplay = "拼图",
        settingsSectionData = "数据",
        settingsSectionAbout = "关于",
        settingsThemeLight = "浅色",
        settingsThemeDark = "深色",
        settingsThemeHighContrast = "高对比",
        settingsTextScale = "文字大小",
        settingsTextScaleStandard = "标准",
        settingsTextScaleLarge = "大",
        settingsTextScaleXLarge = "特大",
        settingsReduceMotion = "减少动效",
        settingsHaptics = "触觉反馈",
        settingsSound = "提示音",
        settingsVolume = "音量",
        settingsEdgeStyle = "拼片轮廓",
        edgeJigsaw = "经典齿边",
        edgeSquare = "经典方片",
        settingsGhostOpacity = "参考图不透明度",
        settingsMrPieceSize = "MR 拼片大小",
        settingsAbout = "关于 SpatialPuzzle",
        settingsLicense = "开源许可",
        settingsPrivacy = "隐私政策",
        settingsCredits = "素材台账",
        settingsVersion = "版本",
        settingsClose = "关闭",
        settingsOn = "开",
        settingsOff = "关",

        stateLoading = "加载中…",
        retry = "重试",
        back = "返回",
        ok = "确定",
        errorGeneric = "出了点问题，请重试",
        toastDismissA11y = "关闭提示",

        planeWaiting = "缓慢环顾房间，识别桌面或墙面",
        planeNone = "没找到足够大的平面，请换一张桌子或墙面，或返回面板模式",
        planeLost = "平面跟踪中断，请看向原来的桌面/墙面",
        permSpatialNeeded = "需要空间数据权限来识别桌面/墙面；也可以先用面板模式",
        mrPlaneDesk = "桌面",
        mrPlaneWall = "墙面",
        mrNextPiece = "下一块",
        mrGather = "聚拢散片",
        mrExit = "退出房间",
        mrEntry = "在房间里拼",
        mrHudTitle = "房间拼图",
        mrPlaneCount = "已识别平面",
        mrRecovering = "正在恢复平面跟踪…",
        mrBackToPanel = "返回面板模式",
        mrGatherConfirm = "把未锁定的散片重新散布到棋盘周围？",
        mrPermissionGrant = "授予空间数据权限",
    )

    val EN_US: PuzzleStrings = PuzzleStrings(
        appName = "SpatialPuzzle",
        tagline = "Piece your photos back into the room",
        languageToggleLabel = "中文",
        languageToggleA11y = "Switch to 中文",
        languageNameZh = "中文",
        languageNameEn = "English",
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

        galleryTitleSunsetMountains = "Sunset Mountains",
        galleryTitleNightCity = "Night City",
        galleryTitleOceanLighthouse = "Lighthouse Bay",
        galleryTitleForestFox = "Forest Fox",
        galleryTitleDesertCactus = "Desert Cactus",
        galleryTitleSpacePlanets = "Planet Voyage",
        galleryTitleMandala = "Geometric Mandala",
        galleryTitleKoiPond = "Koi Pond",
        galleryTitleBalloons = "Balloon Fields",
        galleryTitleSnowCabin = "Snow Cabin",
        galleryTitleColorField = "Colour Field",
        galleryTitleFlowerMeadow = "Flower Meadow",
        galleryTitleGingerCat = "Ginger Cat",
        galleryTitleLittleRobot = "Little Robot",

        importFromPhotos = "Choose from photos",
        importFromFiles = "Choose from files",
        importFromShare = "Import from share",
        importGazedrop = "Import from GazeDrop inbox",
        gazedropEmpty = "No images in the GazeDrop inbox yet — send one with GazeDrop",
        imageUnreadable = "This image cannot be read; please choose another",
        pickerUnavailable = "The system picker could not open; you can share an image from your gallery",
        importing = "Importing image…",
        importDone = "Image added to gallery",
        importShareHint = "Open a photo in your gallery or files, tap Share, then choose Spatial Puzzle",

        difficultySection = "Grid size",
        difficultyEasy = "Easy · 3×3",
        difficultyNormal = "Standard · 4×4",
        difficultyHard = "Challenge · 5×5",
        gridLabel = "Grid",

        hintA11y = "Highlight an unsolved piece and its target cell",
        undoA11y = "Undo the last wrong placement",
        pauseA11y = "Pause the timer and freeze pieces",
        resumeA11y = "Resume the timer",
        restartA11y = "Restart this puzzle",
        referenceA11y = "Cycle reference image opacity",
        a11yBoard = "Puzzle board",
        a11yTray = "Piece tray",
        a11yTimer = "Timer",
        a11yProgress = "Progress",
        a11yClose = "Close",
        a11yOpenSettings = "Open settings",
        a11yDifficulty = "Choose grid size",
        a11yHintTarget = "Hint target cell",
        a11yLocked = "Locked",
        pieceStatusTray = "In tray",
        pieceStatusBoard = "On board",
        pieceStatusLocked = "Locked correctly",
        pieceStatusWrong = "Wrong cell",
        pieceDesc = { targetRow, targetCol, _currentRow, _currentCol, status ->
            "Piece: target row ${targetRow + 1}, column ${targetCol + 1}; $status"
        },

        onboardingTitle1 = "Choose a picture and grid",
        onboardingBody1 = "Start with one of the 14 original scene pictures (Sunset Mountains, Night City, Forest Fox, Little Robot and more) or your own photo, then pick 3×3, 4×4 or 5×5.",
        onboardingTitle2 = "Grab and snap",
        onboardingBody2 = "Gaze or point at a piece to highlight it; pinch or press-drag, and it snaps near a cell.",
        onboardingTitle3 = "Feedback and finish",
        onboardingBody3 = "Correct pieces lock with sound and haptics; use hints and the reference; save the finished picture.",
        onboardingNext = "Next",
        onboardingStart = "Start puzzle",
        onboardingSkip = "Skip tour",
        onboardingGotIt = "Got it",
        onboardingHint = "Drag a piece near a cell to snap; correct pieces lock. Use the top-right buttons for gallery and settings.",

        referenceOff = "Reference off",
        referenceLow = "Reference low",
        referenceMid = "Reference mid",
        referenceHigh = "Reference high",
        pauseTitle = "Paused",
        hintUsed = "Hint: the orange piece and its target cell are a pair; the mark fades after 3 seconds.",
        settingsButton = "Settings",
        deskNoGameTitle = "Pick a picture from the gallery",
        deskNoGameBody = "Open the gallery to choose one of 14 original/CC0 pictures or import your own photo, then pick 3×3, 4×4 or 5×5.",
        cropSliderA11y = "Crop frame size slider",
        cropFrameA11y = "Square crop frame; drag to move",

        completeCardTitle = "Puzzle complete!",
        completeSaveImage = "Save completed image",
        completeSaveOk = "Saved to Pictures/SpatialPuzzle",
        completeSaveFailed = "Could not save; please try again",
        completePlayAgain = "Play again",
        completeChangeImage = "Change picture",
        completeNewRecord = "New record!",
        completeViewRecords = "View records",
        completeDifficultyLabel = "Grid",
        completeStats = { timeText, moves, hints -> "Time $timeText · $moves moves · $hints hints" },

        confirmNewGameTitle = "Start a new puzzle?",
        confirmNewGameBody = "Your current progress is saved automatically",
        confirmRestartTitle = "Restart?",
        confirmRestartBody = "Restart? Current progress will be cleared; best records are kept.",
        confirmSameSeed = "Same seed",
        confirmNewSeed = "Shuffle again",
        confirmCancel = "Cancel",
        confirmConfirm = "Confirm",
        confirmDelete = "Delete",

        gallerySectionBuiltin = "Built-in library",
        gallerySectionUser = "My photos",
        galleryUserEmpty = "No imported photos yet; add one from photos, files, share or the GazeDrop inbox below.",
        galleryImportSection = "Import pictures",
        galleryStartPuzzle = "Start puzzle",
        galleryChooseDifficulty = "Choose grid",
        galleryBestByGrid = "Best by grid",
        galleryNoBest = "No records yet",
        galleryBestMark = { n, timeText, moves -> "$n×$n  $timeText · $moves moves" },
        galleryDeleteUser = "Remove this picture",
        galleryDeleteConfirm = "Remove this imported picture from the gallery? Its private copy will be deleted.",
        galleryDeleteDone = "Picture removed",
        galleryRecordsSection = "Records",

        settingsTitle = "Settings",
        settingsSectionLanguage = "Language",
        settingsSectionAppearance = "Appearance & accessibility",
        settingsSectionFeedback = "Sound & haptics",
        settingsSectionGameplay = "Puzzle",
        settingsSectionData = "Data",
        settingsSectionAbout = "About",
        settingsThemeLight = "Light",
        settingsThemeDark = "Dark",
        settingsThemeHighContrast = "High contrast",
        settingsTextScale = "Text size",
        settingsTextScaleStandard = "Standard",
        settingsTextScaleLarge = "Large",
        settingsTextScaleXLarge = "Extra large",
        settingsReduceMotion = "Reduce motion",
        settingsHaptics = "Haptic feedback",
        settingsSound = "Sound effects",
        settingsVolume = "Volume",
        settingsEdgeStyle = "Piece outline",
        edgeJigsaw = "Classic jigsaw",
        edgeSquare = "Square pieces",
        settingsGhostOpacity = "Reference opacity",
        settingsMrPieceSize = "MR piece size",
        settingsAbout = "About SpatialPuzzle",
        settingsLicense = "Open-source licenses",
        settingsPrivacy = "Privacy policy",
        settingsCredits = "Asset credits",
        settingsVersion = "Version",
        settingsClose = "Close",
        settingsOn = "On",
        settingsOff = "Off",

        stateLoading = "Loading…",
        retry = "Retry",
        back = "Back",
        ok = "OK",
        errorGeneric = "Something went wrong; please try again",
        toastDismissA11y = "Dismiss message",

        planeWaiting = "Slowly look around the room to find a table or wall",
        planeNone = "No large enough plane found — try another table or wall, or return to panel mode",
        planeLost = "Plane tracking lost — look at the original table or wall",
        permSpatialNeeded = "Spatial data permission is needed to find tables and walls; you can keep using panel mode",
        mrPlaneDesk = "Tabletop",
        mrPlaneWall = "Wall",
        mrNextPiece = "Next piece",
        mrGather = "Gather pieces",
        mrExit = "Exit room",
        mrEntry = "Puzzle in room",
        mrHudTitle = "Room puzzle",
        mrPlaneCount = "Planes found",
        mrRecovering = "Recovering plane tracking…",
        mrBackToPanel = "Back to panel mode",
        mrGatherConfirm = "Rescatter unlocked pieces around the board?",
        mrPermissionGrant = "Grant spatial data permission",
    )

    /** 按语言标签取文案银行；未知值回退中文（默认语言）。 */
    fun forLocale(locale: PuzzleLocale): PuzzleStrings = when (locale) {
        PuzzleLocale.ZH_CN -> ZH_CN
        PuzzleLocale.EN_US -> EN_US
    }
}
