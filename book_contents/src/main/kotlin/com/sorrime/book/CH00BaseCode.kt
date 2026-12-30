package com.sorrime.book

import com.sorrime.vulkan.GlfwConstants
import com.sorrime.vulkan.glfw.Glfw
import com.sorrime.vulkan.memory.C_NULL
import com.sorrime.vulkan.memory.NativeArena
import org.graalvm.word.Pointer

class HelloTriangleApplication(private val arena: NativeArena) {
    private var window : Pointer = C_NULL()

    fun run() {
        initWindow()
        initVulkan()
        mainLoop()
        cleanup()
    }

    private fun initWindow() {
        Glfw.glfwInit()

        Glfw.glfwWindowHint(GlfwConstants.clientApi(), GlfwConstants.noApi())
        Glfw.glfwWindowHint(GlfwConstants.resizable(), GlfwConstants.falseValue())

        window = Glfw.glfwCreateWindow(800, 600, arena.allocString("Vulkan").pointer, C_NULL(), C_NULL())
        check(!window.isNull) { "glfwCreateWindow failed" }
    }

    private fun initVulkan() {

    }

    private fun mainLoop() {
        while (Glfw.glfwWindowShouldClose(window) == 0) {
            Glfw.glfwPollEvents()
        }
    }

    private fun cleanup() {
        Glfw.glfwDestroyWindow(window)
        Glfw.glfwTerminate()
    }
}

fun main() {
    val arena = NativeArena()

    try {
        arena.use {
            HelloTriangleApplication(it).run()
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}