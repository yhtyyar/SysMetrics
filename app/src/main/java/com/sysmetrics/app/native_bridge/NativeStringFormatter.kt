package com.sysmetrics.app.native_bridge

import com.sysmetrics.app.domain.formatter.IStringFormatter

/**
 * Native implementation of string formatting.
 * Uses JNI for zero-allocation string formatting.
 *
 * The JNI symbols are exported for [NativeMetrics] only
 * (`Java_com_sysmetrics_app_native_1bridge_NativeMetrics_*`), so this class delegates
 * to it instead of declaring its own `external` methods, which had no implementation.
 * [NativeMetrics] falls back to Kotlin formatting if the native call fails.
 */
class NativeStringFormatter : IStringFormatter {

    override fun formatTime(hour: Int, minute: Int): String =
        NativeMetrics.formatTimeNative(hour, minute, true)

    override fun formatCpu(cpuPercent: Float): String =
        NativeMetrics.formatCpuNative(cpuPercent)

    override fun formatRam(usedMb: Long, totalMb: Long): String =
        NativeMetrics.formatRamNative(usedMb, totalMb)

    override fun formatSelfStats(cpuPercent: Float, ramMb: Long): String =
        NativeMetrics.formatSelfStatsNative(cpuPercent, ramMb)

    override fun isNativeAvailable(): Boolean = NativeMetrics.isNativeAvailable()
}
