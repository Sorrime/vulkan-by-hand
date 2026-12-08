package com.sorrime.vulkan.types

import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer

/**
 * 指针数组的 Kotlin 视图。
 *
 * [pointer] 指向第一个指针槽，[count] 是容量；内存由 [com.sorrime.vulkan.memory.NativeArena] 持有。
 */
class NativePointerArray internal constructor(
    private val address: WordPointer,
    val count: Int,
) {
    val pointer: WordPointer
        get() = address

    operator fun get(index: Int): Pointer {
        require(index in 0 until count) { "index $index out of bounds: 0..<${count}" }
        return address.read(index)
    }

    operator fun set(index: Int, value: Pointer) {
        require(index in 0 until count) { "index $index out of bounds: 0..<${count}" }
        address.write(index, value)
    }
}
