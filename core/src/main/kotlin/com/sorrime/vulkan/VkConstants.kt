package com.sorrime.vulkan

import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.constant.CConstant

/** 直接从 vulkan.h 取宏/枚举常量，避免手抄魔法数字。 */
@CContext(VkDirectives::class)
object VkConstants {

    @JvmStatic
    @CConstant("VK_SUCCESS")
    external fun vkSuccess(): Int

    @JvmStatic
    @CConstant("VK_ERROR_LAYER_NOT_PRESENT")
    external fun errorLayerNotPresent(): Int

    @JvmStatic
    @CConstant("VK_STRUCTURE_TYPE_APPLICATION_INFO")
    external fun structureTypeApplicationInfo(): Int

    @JvmStatic
    @CConstant("VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO")
    external fun structureTypeInstanceCreateInfo(): Int

    @JvmStatic
    @CConstant("VK_API_VERSION_1_0")
    external fun apiVersion10(): Int

    @JvmStatic
    @CConstant("VK_API_VERSION_1_4")
    external fun apiVersion14(): Int
}
