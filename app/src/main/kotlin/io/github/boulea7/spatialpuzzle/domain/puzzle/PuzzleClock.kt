package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * 可注入时钟（SPEC §11.1：假时钟驱动计时测试）。
 * 领域层只依赖 [Clock] 接口；生产用 [SystemClock]，测试用 [MutableClock]。
 */
interface Clock {
    fun nowMs(): Long
}

/** 可手动推进的假时钟。 */
class MutableClock(var now: Long = 0L) : Clock {
    override fun nowMs(): Long = now

    fun advance(deltaMs: Long): Long {
        now += deltaMs
        return now
    }
}

/** 生产时钟：墙钟毫秒（[System.currentTimeMillis]，java.lang.System 允许）。 */
object SystemClock : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()
}

/**
 * 活跃时长计时器：只累加 RUNNING 区间；[pause] 结算当前区间并停止，
 * [resume] 开启新区间，暂停缺口被排除（SPEC §7.3）。
 *
 * 引擎状态采用等价的时间戳模型（[PuzzleState.elapsedActiveMs] +
 * [PuzzleState.startedAtMs]）；本类供需要独立计时器的 UI/模拟层复用，
 * 也是 `PuzzleClockTest` 的直接被测对象。
 */
class ActiveTimer {
    private var accumulatedMs: Long = 0L
    private var runningSinceMs: Long? = null

    val isRunning: Boolean get() = runningSinceMs != null

    /** 开始/继续一个 RUNNING 区间；已在运行时幂等。 */
    fun start(nowMs: Long) {
        if (runningSinceMs == null) runningSinceMs = nowMs
    }

    /** 暂停：把当前 RUNNING 区间结算进累计值。 */
    fun pause(nowMs: Long) {
        val since = runningSinceMs ?: return
        accumulatedMs += (nowMs - since).coerceAtLeast(0L)
        runningSinceMs = null
    }

    /** 恢复：以 [nowMs] 为新区间起点（暂停时长不计入）。 */
    fun resume(nowMs: Long) {
        if (runningSinceMs == null) runningSinceMs = nowMs
    }

    /** 截至 [nowMs] 的活跃总时长（已结算 + 当前运行区间）。 */
    fun elapsed(nowMs: Long): Long {
        val current = runningSinceMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
        return accumulatedMs + current
    }

    /** 测试/重置用：清零。 */
    fun reset() {
        accumulatedMs = 0L
        runningSinceMs = null
    }
}

/**
 * 毫秒 → `mm:ss`（分钟不封顶，59:59 之后继续进位为 60:00 等）。
 * 端点契约：0→00:00、59000→00:59、60000→01:00、3599000→59:59、2700000→45:00。
 */
fun formatMmSs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
