package com.sorrime.vulkan.types

import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CTypeConversion

/**
 * NativeArena 持有的 C 字符串视图。
 *
 * 生命周期由 [com.sorrime.vulkan.memory.NativeArena] 管理，外部只能通过 [pointer] 传给 C。
 */
class NativeString internal constructor(
    private val holder: CTypeConversion.CCharPointerHolder,
) {

    val pointer: CCharPointer
        get() = holder.get()

    internal fun release() {
        holder.close()
    }
}
