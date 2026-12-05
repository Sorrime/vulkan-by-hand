package com.sorrime.vulkan.ptr.utils

import com.sorrime.vulkan.ptr.NativeArena
import org.graalvm.nativeimage.c.struct.SizeOf
import org.graalvm.word.PointerBase
import org.graalvm.word.WordFactory

/**
 * 按 @CStruct 类型分配。
 *
 * native-image 的 [SizeOf] 要求参数是编译期常量 `Class`，直接传泛型
 * `Class<T>` 会报 "parameter is not a compile time constant"。所以这里用
 * reified 内联函数：调用点的 `VkApplicationInfo::class.java` 在字节码里
 * 就是一条 `ldc`，能被常量折叠。
 */

inline fun <reified T : PointerBase> NativeArena.callocStruct(): T =
    calloc(SizeOf.unsigned(T::class.java))

/** 分配 count 个连续 @CStruct；元素用 `addressOf(i)` 访问。 */
inline fun <reified T : PointerBase> NativeArena.callocArray(count: Int): T =
    calloc(WordFactory.unsigned(SizeOf.get(T::class.java).toLong() * count))
