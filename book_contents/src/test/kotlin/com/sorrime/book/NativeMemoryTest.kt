package com.sorrime.book

import com.sorrime.vulkan.memory.C_NULL
import com.sorrime.vulkan.memory.NativeArena
import com.sorrime.vulkan.types.allocInt
import org.junit.jupiter.api.Assumptions.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NativeMemoryTest {

    @Test
    fun `int slot starts zero and is writable`() {
        assumeTrue(isNativeImage(), "only runs inside a native image")

        NativeArena().use { arena ->
            val value = arena.allocInt()
            assertEquals(0, value.value)

            value.value = 42
            assertEquals(42, value.value)
        }
    }

    @Test
    fun `pointer array has fixed count and bounds checks`() {
        assumeTrue(isNativeImage(), "only runs inside a native image")

        NativeArena().use { arena ->
            val array = arena.allocPointerArray(2)
            assertEquals(2, array.count)

            array[0] = C_NULL()
            assertTrue(array[0].isNull)

            var threw = false
            try {
                array[2]
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue(threw, "array[2] should throw")
        }
    }

    @Test
    fun `string pointer is non-null while arena is open`() {
        assumeTrue(isNativeImage(), "only runs inside a native image")

        NativeArena().use { arena ->
            val string = arena.allocString("vulkan-by-hand")
            assertTrue(string.pointer.isNonNull)
        }
    }
}

private fun isNativeImage(): Boolean =
    System.getProperty("org.graalvm.nativeimage.imagecode") != null