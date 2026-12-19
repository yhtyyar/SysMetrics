package com.sysmetrics.app.native_bridge

import com.sysmetrics.app.domain.collector.ICpuMetricsCollector

/**
 * Native implementation of CPU metrics collection.
 * Uses JNI for high-performance CPU monitoring.
 *
 * The JNI symbols are exported for [NativeMetrics] only
 * (`Java_com_sysmetrics_app_native_1bridge_NativeMetrics_*`), so this class delegates
 * to it instead of declaring its own `external` methods, which had no implementation.
 */
class NativeCpuMetricsCollector : ICpuMetricsCollector {

    override fun getCpuUsage(): Float = NativeMetrics.getCpuUsageNative()

    override fun resetBaseline() = NativeMetrics.resetCpuBaselineNative()

    override fun getCoreCount(): Int = NativeMetrics.getCpuCoreCountNative()

    override fun getProcessCpuStatsNative(pid: Int): ICpuMetricsCollector.ProcessCpuData? =
        NativeMetrics.getProcessCpuStatsNative(pid)?.let {
            ICpuMetricsCollector.ProcessCpuData(
                utime = it.utime,
                stime = it.stime,
                totalTime = it.totalTime
            )
        }

    override fun isNativeAvailable(): Boolean = NativeMetrics.isNativeAvailable()
}
