package com.sorrime.vulkan.structs

import com.sorrime.vulkan.VkDirectives
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.word.Pointer
import org.graalvm.word.PointerBase

/**
 * VkApplicationInfo。
 *
 * 字段名必须和 vulkan.h 里一字不差：native-image 生成 offsetof 查询时按名字匹配。
 * Word 类型（指针）的 setter 参数写成可空，否则 Kotlin 会插入
 * checkNotNullExpressionValue(Object, ...)，把 Word 当 Object 传，native-image 直接报错。
 */

@CContext(VkDirectives::class)
@CStruct("VkApplicationInfo")
interface VkApplicationInfo : PointerBase {

    @CField("sType")
    fun sType(): Int

    @CField("sType")
    fun sType(value: Int)

    @CField("pNext")
    fun pNext(): Pointer?

    @CField("pNext")
    fun pNext(value: Pointer?)

    @CField("pApplicationName")
    fun applicationName(): CCharPointer?

    @CField("pApplicationName")
    fun applicationName(value: CCharPointer?)

    @CField("applicationVersion")
    fun applicationVersion(): Int

    @CField("applicationVersion")
    fun applicationVersion(value: Int)

    @CField("pEngineName")
    fun engineName(): CCharPointer?

    @CField("pEngineName")
    fun engineName(value: CCharPointer?)

    @CField("engineVersion")
    fun engineVersion(): Int

    @CField("engineVersion")
    fun engineVersion(value: Int)

    @CField("apiVersion")
    fun apiVersion(): Int

    @CField("apiVersion")
    fun apiVersion(value: Int)
}
