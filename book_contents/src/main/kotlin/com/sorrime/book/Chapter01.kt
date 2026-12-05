package com.sorrime.book

import com.sorrime.vulkan.VulkanLoader
import com.sorrime.vulkan.formatVersion

/**
 * 入口。
 *
 * 这段代码依赖 GraalVM Native Image 的 C 接口，JVM 上跑不了：
 * `@CFunction` 在 JVM 上只是没有实现的 native 方法。
 */
fun main() {
    if (System.getProperty("org.graalvm.nativeimage.imagecode") == null) {
        System.err.println("Chapter01 只能在 native image 里运行，请用 ./gradlew :book_contents:nativeRun")
        return
    }
    Chapter01().run()
}

/**
 * 第 01 章：创建 VkInstance，列出 instance extension 与 layer，然后销毁。
 */
class Chapter01 {

    fun run() {
        val vulkan = VulkanLoader.open()
        vulkan.use { vulkan ->
            println("loader version: " + formatVersion(vulkan.loaderVersion))
            println("validation layer: " + if (vulkan.validationEnabled) "VK_LAYER_KHRONOS_validation (on)" else "off")

            val extensions = vulkan.extensions()
            println("instance extensions: " + extensions.size)
            for (name in extensions.take(8)) {
                println("  - $name")
            }

            val layers = vulkan.layers()
            println("instance layers: " + layers.size)
            for (name in layers.take(8)) {
                println("  - $name")
            }

            println("OK")
        }
    }
}
