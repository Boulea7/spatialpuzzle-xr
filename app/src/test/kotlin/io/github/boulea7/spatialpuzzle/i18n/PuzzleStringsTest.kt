package io.github.boulea7.spatialpuzzle.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP2 领域状态机文案契约：任务卡钉死的 zh/en 逐字副本必须落在
 * [PuzzleStringsBank]，且两语言键集合一致（lambda 占位符顺序一致）。
 * WP6 控制条/状态胶囊直接消费这些键，不再硬编码字符串。
 */
class PuzzleStringsTest {

    @Test
    fun wp2DomainCopyMatchesContractZh() {
        val zh = PuzzleStringsBank.ZH_CN
        assertEquals("准备开始", zh.phaseReady)
        assertEquals("进行中", zh.phasePlaying)
        assertEquals("已暂停", zh.phasePaused)
        assertEquals("拼图完成", zh.phaseCompleted)
        assertEquals("用时", zh.timerLabel)
        assertEquals("步数", zh.movesLabel)
        assertEquals("已拼 3/9", zh.piecesProgress(3, 9))
        assertEquals("已拼 0/16", zh.piecesProgress(0, 16))
        assertEquals("提示", zh.hintButton)
        assertEquals("撤销", zh.undoButton)
        assertEquals("暂停", zh.pauseButton)
        assertEquals("继续", zh.resumeButton)
        assertEquals("重开", zh.restartButton)
        assertEquals("参考图", zh.referenceButton)
        assertEquals("拼对了", zh.snapLocked)
        assertEquals("计时已暂停，碎片不可拖动", zh.pausedHint)
    }

    @Test
    fun wp2DomainCopyMatchesContractEn() {
        val en = PuzzleStringsBank.EN_US
        assertEquals("Ready", en.phaseReady)
        assertEquals("Playing", en.phasePlaying)
        assertEquals("Paused", en.phasePaused)
        assertEquals("Completed", en.phaseCompleted)
        assertEquals("Time", en.timerLabel)
        assertEquals("Moves", en.movesLabel)
        assertEquals("3/9 placed", en.piecesProgress(3, 9))
        assertEquals("0/16 placed", en.piecesProgress(0, 16))
        assertEquals("Hint", en.hintButton)
        assertEquals("Undo", en.undoButton)
        assertEquals("Pause", en.pauseButton)
        assertEquals("Resume", en.resumeButton)
        assertEquals("Restart", en.restartButton)
        assertEquals("Reference", en.referenceButton)
        assertEquals("Correct", en.snapLocked)
        assertEquals("Timer paused — pieces cannot move", en.pausedHint)
    }

    @Test
    fun wp3CropCopyMatchesContract() {
        val zh = PuzzleStringsBank.ZH_CN
        assertEquals("调整裁剪框", zh.cropTitle)
        assertEquals("拖动框体或滑块，选择正方形区域", zh.cropHint)
        assertEquals("开始拼图", zh.cropConfirm)

        val en = PuzzleStringsBank.EN_US
        assertEquals("Adjust crop", en.cropTitle)
        assertEquals("Drag the frame or slider to choose a square area", en.cropHint)
        assertEquals("Start puzzle", en.cropConfirm)
    }

    @Test
    fun wp4RecordsAndDataCopyMatchesContract() {
        val zh = PuzzleStringsBank.ZH_CN
        assertEquals("图库与战绩", zh.recordsTitle)
        assertEquals("最佳用时", zh.bestTime)
        assertEquals("最少步数", zh.bestMoves)
        assertEquals("完成局数", zh.completedCount)
        assertEquals("最近对局", zh.recentGames)
        assertEquals("新纪录 · 用时", zh.newRecordTime)
        assertEquals("新纪录 · 步数", zh.newRecordMoves)
        assertEquals("完成第一局后，最佳纪录会出现在这里", zh.recordsEmpty)
        assertEquals("存档损坏，已从备份恢复或已开新局", zh.saveCorrupt)
        assertEquals("清除全部数据", zh.clearData)
        assertEquals("将删除存档、战绩与导入图片（设置保留），确定？", zh.clearDataConfirm)
        assertEquals("已清除全部数据", zh.clearDataDone)

        val en = PuzzleStringsBank.EN_US
        assertEquals("Gallery & Records", en.recordsTitle)
        assertEquals("Best time", en.bestTime)
        assertEquals("Best moves", en.bestMoves)
        assertEquals("Completed", en.completedCount)
        assertEquals("Recent games", en.recentGames)
        assertEquals("New best time", en.newRecordTime)
        assertEquals("New best moves", en.newRecordMoves)
        assertEquals("Complete your first puzzle and best records will appear here", en.recordsEmpty)
        assertEquals("Save corrupted — recovered from backup or a new game started", en.saveCorrupt)
        assertEquals("Clear all data", en.clearData)
        assertEquals(
            "This deletes saves, records and imported images; settings are kept. Continue?",
            en.clearDataConfirm,
        )
        assertEquals("All data cleared", en.clearDataDone)
    }

    @Test
    fun localesResolveAndTag() {
        assertEquals("zh-CN", PuzzleLocale.ZH_CN.tag)
        assertEquals("en-US", PuzzleLocale.EN_US.tag)
        assertEquals(PuzzleStringsBank.ZH_CN, PuzzleStringsBank.forLocale(PuzzleLocale.ZH_CN))
        assertEquals(PuzzleStringsBank.EN_US, PuzzleStringsBank.forLocale(PuzzleLocale.EN_US))
        // 默认语言为中文。
        assertEquals(PuzzleStringsBank.ZH_CN, PuzzleStringsBank.forLocale(PuzzleLocale.ZH_CN))
        assertTrue(PuzzleStringsBank.ZH_CN.appName.isNotBlank())
        assertTrue(PuzzleStringsBank.EN_US.appName.isNotBlank())
    }
}
