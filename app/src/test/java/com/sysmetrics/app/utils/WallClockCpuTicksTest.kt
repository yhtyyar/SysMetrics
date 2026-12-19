package com.sysmetrics.app.utils

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Denominator used for per-process CPU% when /proc/stat is unreadable (Android 8+).
 */
class WallClockCpuTicksTest {

    private val oneSecondNanos = 1_000_000_000L

    @Test
    fun `one second on four cores is 400 ticks`() {
        assertEquals(400L, ProcessStatsCollector.wallClockCpuTicks(oneSecondNanos, 4))
    }

    @Test
    fun `delta gives system-wide percent for process ticks`() {
        val t0 = ProcessStatsCollector.wallClockCpuTicks(5 * oneSecondNanos, 4)
        val t1 = ProcessStatsCollector.wallClockCpuTicks(6 * oneSecondNanos, 4)
        val processTicks = 50L // half a core for one second
        assertEquals(12.5f, processTicks.toFloat() / (t1 - t0) * 100f, 0.001f)
    }

    @Test
    fun `non-positive core count is treated as one core`() {
        assertEquals(100L, ProcessStatsCollector.wallClockCpuTicks(oneSecondNanos, 0))
    }
}
