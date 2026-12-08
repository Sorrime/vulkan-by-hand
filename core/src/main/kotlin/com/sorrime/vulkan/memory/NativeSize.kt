package com.sorrime.vulkan.memory

import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.constant.CConstant

@CContext(NativeSizeDirectives::class)
internal object NativeSize {
    @JvmStatic
    @CConstant("INTPTR_MAX")
    external fun intPtrMax(): Long

    /**
     * 指针宽度（字节）。
     *
     * INTPTR_MAX 是“有符号指针整数”的最大值：
     * - 64 位：0x7FFF...，63 个 1，(63 + 1) / 8 = 8
     * - 32 位：0x7FFFFFFF，31 个 1，(31 + 1) / 8 = 4
     */
    fun getPointerBytes(): Int {
        val bytes = (java.lang.Long.bitCount(intPtrMax()) + 1) / 8
        check(bytes == 4 || bytes == 8) { "unexpected pointer width: $bytes" }
        return bytes
    }
}

private class NativeSizeDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<stdint.h>")
}
