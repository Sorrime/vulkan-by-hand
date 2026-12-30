package com.sorrime.vulkan.glfw

import com.sorrime.vulkan.DlDirectives
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.function.CFunction
import org.graalvm.nativeimage.c.function.CFunctionPointer
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.word.Pointer


@CContext(DlDirectives::class)
object GlfwEntryPoints {

    @JvmStatic
    @CFunction("dlopen")
    external fun dlopen(file: CCharPointer, flags: Int): Pointer

    @JvmStatic
    @CFunction("dlsym")
    external fun init(library: Pointer, name: CCharPointer): glfwInit

    @JvmStatic
    @CFunction("dlsym")
    external fun createWindow(library: Pointer, name: CCharPointer): glfwCreateWindow

    @JvmStatic
    @CFunction("dlsym")
    external fun windowHint(library: Pointer, name: CCharPointer): glfwWindowHint

    @JvmStatic
    @CFunction("dlsym")
    external fun windowShouldClose(library: Pointer, name: CCharPointer): glfwWindowShouldClose

    @JvmStatic
    @CFunction("dlsym")
    external fun pollEvents(library: Pointer, name: CCharPointer): glfwPollEvents

    @JvmStatic
    @CFunction("dlsym")
    external fun destroyWindow(library: Pointer, name: CCharPointer): glfwDestroyWindow

    @JvmStatic
    @CFunction("dlsym")
    external fun terminate(library: Pointer, name: CCharPointer): glfwTerminate
}

interface glfwInit : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke() : Int
}

interface glfwWindowHint : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(option: Int, value: Int)
}

interface glfwCreateWindow : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(
        width: Int,
        height: Int,
        title: CCharPointer,
        monitor: Pointer,
        share: Pointer,
    ): Pointer   // GLFWwindow*
}

interface glfwWindowShouldClose : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(window: Pointer): Int
}

interface glfwPollEvents : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke()
}

interface glfwDestroyWindow : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(window: Pointer)
}

interface glfwTerminate : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke()
}