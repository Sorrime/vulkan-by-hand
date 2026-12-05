package com.sorrime.vulkan.ptr

import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CTypeConversion

/**
 * Kotlin String 的 C 视图。
 *
 * [CTypeConversion.toCString] 会把字符串 pin 住并返回一个 holder，
 * holder 关闭前 [ptr] 才有效。不要存 [ptr] 到 holder 之外的地方。
 */

class CString private constructor(
    private val holder: CTypeConversion.CCharPointerHolder,
) : AutoCloseable {

    val ptr: CCharPointer
        get() = holder.get()

    override fun close() {
        holder.close()
    }

    companion object {
        fun of(value: String): CString = CString(CTypeConversion.toCString(value))
    }
}
