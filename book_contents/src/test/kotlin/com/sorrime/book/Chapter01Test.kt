package com.sorrime.book

import com.sorrime.vulkan.VulkanLoader
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * 第 01 章的验收测试：真的创建 instance、枚举、销毁。
 *
 * 它只能跑在 native image 里（`./gradlew :book_contents:nativeTest`）。
 * 在 JVM 上 `assumeTrue` 会让它记为 skipped，而不是崩在 UnsatisfiedLinkError。
 */
class Chapter01Test {

    @Test
    fun `creates instance and enumerates extensions and layers`() {
        assumeTrue(isNativeImage(), "only runs inside a native image")

        val vulkan = VulkanLoader.open(validation = true)
        vulkan.use { vulkan ->
            assertTrue(vulkan.loaderVersion > 0, "loader 版本应该大于 0")
            assertTrue(vulkan.validationEnabled, "这里要求 validation layer 已启用")

            val extensions = vulkan.extensions()
            assertTrue(extensions.isNotEmpty(), "instance extensions 不应为空")

            val layers = vulkan.layers()
            assertTrue(
                layers.contains("VK_LAYER_KHRONOS_validation"),
                "层枚举里应该有 VK_LAYER_KHRONOS_validation，实际是 $layers",
            )
        }
    }
}

private fun isNativeImage(): Boolean =
    System.getProperty("org.graalvm.nativeimage.imagecode") != null
