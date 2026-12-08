package com.sorrime.vulkan

import org.graalvm.nativeimage.c.CContext

/**
 * C 接口上下文。
 *
 * native-image 在构建期会生成一段 C 代码，用真实头文件查询结构体布局和宏的值，
 * 所以每个带 @CFunction / @CStruct / @CConstant 的类都必须挂上 @CContext。
 */
class VkDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf(
        "<vulkan/vulkan.h>"
    )
}
