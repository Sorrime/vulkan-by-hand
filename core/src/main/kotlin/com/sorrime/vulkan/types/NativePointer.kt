package com.sorrime.vulkan.types

import com.sorrime.vulkan.memory.NativeArena
import com.sorrime.vulkan.memory.NativeSize
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer

class NativePointer internal constructor(
    private val slot: WordPointer,
) {
    var value: Pointer
        get() = slot.read()
        set(v) = slot.write(v)

    val pointer: WordPointer
        get() = slot
}

fun NativeArena.allocPointer(): NativePointer =
    NativePointer(callocBytes(NativeSize.getPointerBytes().toLong()))