package com.sysmetrics.app.native_bridge

import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards against `No implementation found` at runtime: every `external` method of the
 * JNI bridge classes in use must have a matching `Java_<class>_<method>` symbol in the C++ sources.
 */
class JniBindingTest {

    private val cppSources: String by lazy {
        val dir = listOf("src/main/cpp", "app/src/main/cpp").map(::File).first { it.isDirectory }
        dir.listFiles { f -> f.extension == "cpp" }!!.joinToString("\n") { it.readText() }
    }

    private fun jniMangle(s: String) = s.replace("_", "_1").replace('.', '_')

    private fun missingSymbols(clazz: Class<*>): List<String> =
        clazz.declaredMethods
            .filter { Modifier.isNative(it.modifiers) }
            .map { "Java_${jniMangle(clazz.name)}_${jniMangle(it.name)}" }
            .filterNot { cppSources.contains("$it(") }

    @Test
    fun `NativeMetrics external methods all have JNI implementations`() {
        val missing = missingSymbols(NativeMetrics::class.java)
        assertTrue("Missing JNI symbols: $missing", missing.isEmpty())
    }

    @Test
    fun `NativeAnalytics external methods all have JNI implementations`() {
        val missing = missingSymbols(NativeAnalytics::class.java)
        assertTrue("Missing JNI symbols: $missing", missing.isEmpty())
    }

    @Test
    fun `formatter and cpu collector declare no unbound external methods`() {
        val missing = missingSymbols(NativeStringFormatter::class.java) +
            missingSymbols(NativeCpuMetricsCollector::class.java)
        assertTrue("Missing JNI symbols: $missing", missing.isEmpty())
    }

    @Test
    fun `formatter falls back to Kotlin formatting when the library is not loaded`() {
        val formatter = NativeStringFormatter()
        val expected = String.format("Self: %.1f%% / %dM", 2.5f, 49L)
        assertTrue(formatter.formatSelfStats(2.5f, 49L) == expected)
    }
}
