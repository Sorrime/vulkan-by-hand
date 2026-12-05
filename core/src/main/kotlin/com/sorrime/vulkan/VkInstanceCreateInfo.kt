package com.sorrime.vulkan

import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer
import org.graalvm.word.PointerBase

/**
 * VkInstanceCreateInfo。
 *
 * 这是典型的 sType/pNext 链头：sType 必须写对，pNext 为 null 表示没有扩展链。
 */
@CStruct("VkInstanceCreateInfo")
@CContext(VkDirectives::class)
interface VkInstanceCreateInfo : PointerBase {

    @CField("sType")
    fun sType(): Int

    @CField("sType")
    fun sType(value: Int)

    @CField("pNext")
    fun pNext(): Pointer?

    @CField("pNext")
    fun pNext(value: Pointer?)

    @CField("flags")
    fun flags(): Int

    @CField("flags")
    fun flags(value: Int)

    @CField("pApplicationInfo")
    fun applicationInfo(): VkApplicationInfo?

    @CField("pApplicationInfo")
    fun applicationInfo(value: VkApplicationInfo?)

    @CField("enabledLayerCount")
    fun enabledLayerCount(): Int

    @CField("enabledLayerCount")
    fun enabledLayerCount(value: Int)

    @CField("ppEnabledLayerNames")
    fun enabledLayerNames(): WordPointer?

    @CField("ppEnabledLayerNames")
    fun enabledLayerNames(value: WordPointer?)

    @CField("enabledExtensionCount")
    fun enabledExtensionCount(): Int

    @CField("enabledExtensionCount")
    fun enabledExtensionCount(value: Int)

    @CField("ppEnabledExtensionNames")
    fun enabledExtensionNames(): WordPointer?

    @CField("ppEnabledExtensionNames")
    fun enabledExtensionNames(value: WordPointer?)
}
