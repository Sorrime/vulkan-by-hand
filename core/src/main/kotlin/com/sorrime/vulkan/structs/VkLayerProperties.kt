package com.sorrime.vulkan.structs

import com.sorrime.vulkan.VkDirectives
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CFieldAddress
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.word.PointerBase

/** VkLayerProperties：用于判断 validation layer 是否可用。 */
@CContext(VkDirectives::class)
@CStruct("VkLayerProperties")
interface VkLayerProperties : PointerBase {

    @CFieldAddress("layerName")
    fun layerName(): CCharPointer

    @CField("specVersion")
    fun specVersion(): Int

    @CField("implementationVersion")
    fun implementationVersion(): Int

    @CFieldAddress("description")
    fun description(): CCharPointer

    fun addressOf(index: Int): VkLayerProperties
}
