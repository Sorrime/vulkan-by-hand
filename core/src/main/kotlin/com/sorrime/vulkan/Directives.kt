package com.sorrime.vulkan

import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.constant.CConstant

/**
 * C 接口上下文。
 *
 * native-image 在构建期会生成一段 C 代码，用真实头文件查询结构体布局和宏的值，
 * 所以每个带 @CFunction / @CStruct / @CConstant 的类都必须挂上 @CContext。
 */
class VkDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<vulkan/vulkan.h>")
}

class DlDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<dlfcn.h>")
}

@CContext(DlDirectives::class)
object DlConstants {
    @JvmStatic
    @CConstant("RTLD_NOW")
    external fun rtldNow(): Int
}

class GlfwDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<GLFW/glfw3.h>")
}

@CContext(GlfwDirectives::class)
object GlfwConstants {
    @JvmStatic @CConstant("GLFW_CLIENT_API")
    external fun clientApi(): Int

    @JvmStatic @CConstant("GLFW_NO_API")
    external fun noApi(): Int

    @JvmStatic @CConstant("GLFW_RESIZABLE")
    external fun resizable(): Int

    @JvmStatic @CConstant("GLFW_FALSE")
    external fun falseValue(): Int
}