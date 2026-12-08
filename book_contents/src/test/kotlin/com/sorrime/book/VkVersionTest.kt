package com.sorrime.book

import com.sorrime.vulkan.formatVersion
import org.junit.jupiter.api.Disabled
import kotlin.test.Test
import kotlin.test.assertEquals

/** 纯逻辑测试：不需要 Vulkan，也不进 native image，`./gradlew :book_contents:test` 就能跑。 */
@Disabled("temporarily focusing on NativeMemoryTest")
class VkVersionTest {

    @Test
    fun `decodes VK_API_VERSION_1_4_363`() {
        assertEquals("1.4.363", formatVersion(0x40416b))
    }

    @Test
    fun `decodes VK_API_VERSION_1_0_0`() {
        assertEquals("1.0.0", formatVersion(0x00400000))
    }

    @Test
    fun `decodes zero`() {
        assertEquals("0.0.0", formatVersion(0))
    }
}
