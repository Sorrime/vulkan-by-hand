package com.sorrime.vulkan.glfw

import com.sorrime.vulkan.DlConstants
import com.sorrime.vulkan.memory.C_NULL
import com.sorrime.vulkan.memory.NativeArena
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CTypeConversion
import org.graalvm.word.Pointer

/**
 * GLFW 的 C 函数是进程全局的，不是“每个应用一个实例”。
 *
 * 这里用 object 暴露静态 API；窗口句柄仍然由 [glfwCreateWindow] 返回的
 * `Pointer` 表示。GLFW 的窗口/事件函数必须在主线程调用，这个对象不提供
 * 多线程安全保证。
 *
 * 注意：native-image 25.0.2 实测不能直接在 object 的静态初始化里用
 * `C_NULL()` 初始化 Word 字段，否则构建期模拟类初始化时会报
 * `Unsupported kind: Object`。因此符号查找结果放在运行期创建的 [Functions]
 * 实例里，object 自身只持有普通对象引用。
 */
object Glfw {

    @Volatile
    private var functions: Functions? = null

    private fun ensureLoaded(): Functions {
        functions?.let { return it }
        synchronized(this) {
            functions?.let { return it }
            val loaded = Functions()
            functions = loaded
            return loaded
        }
    }

    fun glfwInit() = ensureLoaded().glfwInit()

    fun glfwWindowHint(option: Int, value: Int) = ensureLoaded().glfwWindowHint(option, value)

    fun glfwCreateWindow(
        width: Int,
        height: Int,
        title: CCharPointer,
        monitor: Pointer,
        share: Pointer,
    ): Pointer = ensureLoaded().glfwCreateWindow(width, height, title, monitor, share)

    /**
     * 窗口标题的 Kotlin String 重载。
     *
     * 临时 C 字符串只覆盖 glfwCreateWindow 调用；GLFW 会复制标题内容，
     * 所以调用返回后可以关闭 holder。不要把这个方案误用到不会复制输入的 C API。
     */
    fun glfwCreateWindow(
        width: Int,
        height: Int,
        title: String,
        monitor: Pointer,
        share: Pointer,
    ): Pointer {
        val holder = CTypeConversion.toCString(title)
        return holder.use { holder ->
            glfwCreateWindow(width, height, holder.get(), monitor, share)
        }
    }

    /** 窗口模式创建：monitor/share 传 C_NULL，等价于网站里的 nullptr。 */
    fun glfwCreateWindow(width: Int, height: Int, title: String): Pointer =
        glfwCreateWindow(width, height, title, C_NULL(), C_NULL())

    fun glfwWindowShouldClose(window: Pointer): Int = ensureLoaded().glfwWindowShouldClose(window)

    fun glfwPollEvents() = ensureLoaded().glfwPollEvents()

    fun glfwDestroyWindow(window: Pointer) = ensureLoaded().glfwDestroyWindow(window)

    fun glfwTerminate() = ensureLoaded().glfwTerminate()

    /**
     * 一次加载的结果。这里放 Word 字段是安全的：它是运行期创建的实例，
     * 不会在 image 构建期被当作静态字段初始化。
     */
    private class Functions {

        private var library: Pointer = C_NULL()
        private var initFn: glfwInit = C_NULL()
        private var windowHintFn: glfwWindowHint = C_NULL()
        private var createWindowFn: glfwCreateWindow = C_NULL()
        private var windowShouldCloseFn: glfwWindowShouldClose = C_NULL()
        private var pollEventsFn: glfwPollEvents = C_NULL()
        private var destroyWindowFn: glfwDestroyWindow = C_NULL()
        private var terminateFn: glfwTerminate = C_NULL()

        init {
            // 符号名只在 dlsym 时需要，临时 arena 用完即关；函数指针本身和
            // dlopen 句柄在进程内继续有效。
            NativeArena().use { arena ->
                library = GlfwEntryPoints.dlopen(
                    arena.allocString("libglfw.so.3").pointer,
                    DlConstants.rtldNow(),
                )
                check(!library.isNull) { "dlopen libglfw.so.3 failed" }

                initFn = GlfwEntryPoints.init(library, arena.allocString("glfwInit").pointer)
                windowHintFn = GlfwEntryPoints.windowHint(library, arena.allocString("glfwWindowHint").pointer)
                createWindowFn = GlfwEntryPoints.createWindow(library, arena.allocString("glfwCreateWindow").pointer)
                windowShouldCloseFn = GlfwEntryPoints.windowShouldClose(library, arena.allocString("glfwWindowShouldClose").pointer)
                pollEventsFn = GlfwEntryPoints.pollEvents(library, arena.allocString("glfwPollEvents").pointer)
                destroyWindowFn = GlfwEntryPoints.destroyWindow(library, arena.allocString("glfwDestroyWindow").pointer)
                terminateFn = GlfwEntryPoints.terminate(library, arena.allocString("glfwTerminate").pointer)
            }

            check(!initFn.isNull) { "dlsym glfwInit failed" }
            check(!windowHintFn.isNull) { "dlsym glfwWindowHint failed" }
            check(!createWindowFn.isNull) { "dlsym glfwCreateWindow failed" }
            check(!windowShouldCloseFn.isNull) { "dlsym glfwWindowShouldClose failed" }
            check(!pollEventsFn.isNull) { "dlsym glfwPollEvents failed" }
            check(!destroyWindowFn.isNull) { "dlsym glfwDestroyWindow failed" }
            check(!terminateFn.isNull) { "dlsym glfwTerminate failed" }
        }

        fun glfwInit() {
            check(initFn.invoke() != 0) { "glfwInit failed" }
        }

        fun glfwWindowHint(option: Int, value: Int) {
            windowHintFn.invoke(option, value)
        }

        fun glfwCreateWindow(
            width: Int,
            height: Int,
            title: CCharPointer,
            monitor: Pointer,
            share: Pointer,
        ): Pointer = createWindowFn.invoke(width, height, title, monitor, share)

        fun glfwWindowShouldClose(window: Pointer): Int =
            windowShouldCloseFn.invoke(window)

        fun glfwPollEvents() = pollEventsFn.invoke()

        fun glfwDestroyWindow(window: Pointer) = destroyWindowFn.invoke(window)

        fun glfwTerminate() = terminateFn.invoke()
    }
}
