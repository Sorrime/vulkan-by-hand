package com.sorrime.book

import org.graalvm.nativeimage.StackValue
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.constant.CConstant
import org.graalvm.nativeimage.c.function.CFunction
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.struct.SizeOf
import org.graalvm.word.PointerBase

/**
 * 第 00 章：native-image 的 C 接口与 Word 原理。
 *
 * 不写任何自定义 C，只用系统头文件演示四件事：
 *
 * - `@CFunction`：调用 C 函数（libc 默认链接，不需要 `@CLibrary`）
 * - `@CConstant`：构建期从 C 头文件取宏的值
 * - `@CStruct` / `@CField`：构建期用 `offsetof` 查字段偏移
 * - `PointerBase`：C 结构体在 Kotlin 里就是一个机器字
 */
class Chapter00C : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<unistd.h>", "<time.h>")
}

/** @CFunction：把 Kotlin 调用替换成对 C 符号的调用。 */
@CContext(Chapter00C::class)
object LibC {
    @JvmStatic
    @CFunction("getpid")
    external fun getpid(): Int
}

/** @CConstant：宏的值由 native-image 在构建期问 C 探针。 */
@CContext(Chapter00C::class)
object TimeConstants {
    @JvmStatic
    @CConstant("CLOCKS_PER_SEC")
    external fun clocksPerSecond(): Long
}

/**
 * @CStruct：对应 C 的 struct timespec。
 *
 * glibc 只提供了 `struct timespec`，没有同名 typedef，所以这里必须写
 * `"struct timespec"`。native-image 会把这个字符串原样拼进 C 探针，
 * 生成 `sizeof(struct timespec)` 和 `offsetof(struct timespec, tv_sec)`。
 */
@CContext(Chapter00C::class)
@CStruct("struct timespec")
interface Timespec : PointerBase {

    @CField("tv_sec")
    fun tvSec(): Long

    @CField("tv_sec")
    fun tvSec(value: Long)

    @CField("tv_nsec")
    fun tvNsec(): Long

    @CField("tv_nsec")
    fun tvNsec(value: Long)
}

fun main() {
    if (System.getProperty("org.graalvm.nativeimage.imagecode") == null) {
        System.err.println("Chapter00 只能在 native image 里运行，请用 ./gradlew :book_contents:nativeRun")
        return
    }
    Chapter00().run()
}

class Chapter00 {

    fun run() {
        // 1. @CFunction：直接调 C 函数
        println("getpid() = " + LibC.getpid())

        // 2. @CConstant：从 C 头文件取宏
        println("CLOCKS_PER_SEC = " + TimeConstants.clocksPerSecond())

        // 3. @CStruct + @CField：在栈上分配 C 结构体并读写字段
        val timespec = StackValue.get(Timespec::class.java)
        timespec.tvSec(1234)
        timespec.tvNsec(5678)
        println("sizeof(timespec) = " + SizeOf.get(Timespec::class.java))
        println("timespec = ${timespec.tvSec()}.${timespec.tvNsec()}")
    }
}
