package com.sorrime.vulkan.structs

import com.sorrime.vulkan.VkDirectives
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CFieldAddress
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.word.PointerBase

/** VkExtensionProperties：extensionName 是 char[256]，用 @CFieldAddress 取首地址。 */
@CContext(VkDirectives::class)
@CStruct("VkExtensionProperties")
interface VkExtensionProperties : PointerBase {

    @CFieldAddress("extensionName")
    fun extensionName(): CCharPointer

    @CField("specVersion")
    fun specVersion(): Int

    /** 允许把指针当作数组用：array.addressOf(i) 等价于 C 的 array[i]。 */
    fun addressOf(index: Int): VkExtensionProperties
}
