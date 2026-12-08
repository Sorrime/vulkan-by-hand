package com.sorrime.vulkan.types

import com.sorrime.vulkan.memory.NativeArena
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CFloatPointer
import org.graalvm.nativeimage.c.type.CIntPointer


class NativeInt internal constructor(
    private val ptr : CIntPointer
){
    var value : Int
        get() = ptr.read()
        set(v) = ptr.write(v)

    val pointer : CIntPointer
        get() = ptr
}
fun NativeArena.allocInt(initial: Int = 0): NativeInt =
    NativeInt(callocBytes(Int.SIZE_BYTES.toLong())).also {
        it.value = initial
    }


class NativeFloat internal constructor(
    private val ptr : CFloatPointer
){
    var value : Float
        get() = ptr.read()
        set(v) = ptr.write(v)

    val pointer : CFloatPointer
        get() = ptr
}
fun NativeArena.allocFloat(initial: Float = 0.toFloat()): NativeFloat =
    NativeFloat(callocBytes(Float.SIZE_BYTES.toLong())).also {
        it.value = initial
    }


class NativeChar internal constructor(
    private val ptr : CCharPointer
){
    var value : Byte
        get() = ptr.read()
        set(v) = ptr.write(v)

    val pointer : CCharPointer
        get() = ptr
}
fun NativeArena.allocChar(initial: Byte = 0.toByte()): NativeChar =
    NativeChar(callocBytes(Byte.SIZE_BYTES.toLong())).also {
        it.value = initial
    }
