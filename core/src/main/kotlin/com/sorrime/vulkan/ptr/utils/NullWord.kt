package com.sorrime.vulkan.ptr.utils

import org.graalvm.word.PointerBase
import org.graalvm.word.WordFactory

/**
 * C 的 `NULL`。
 *
 * Kotlin 的 `null` 字面量在字节码里是 `ACONST_NULL`，栈类型是 Object；
 * 传给 Word 参数时 native-image 会报 "Expected Word but got Object"。
 * 所以空指针必须用 [WordFactory.nullPointer] 构造，并且带上目标类型：
 *
 * ```
 * val noChain = nullWord<Pointer>()
 * val noName = nullWord<CCharPointer>()
 * ```
 */
fun <T : PointerBase> C_NULL(): T = WordFactory.nullPointer()