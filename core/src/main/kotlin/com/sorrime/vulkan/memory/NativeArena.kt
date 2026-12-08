package com.sorrime.vulkan.memory

import com.sorrime.vulkan.types.NativePointerArray
import com.sorrime.vulkan.types.NativeString
import org.graalvm.nativeimage.UnmanagedMemory
import org.graalvm.nativeimage.c.type.CTypeConversion
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.PointerBase
import org.graalvm.word.UnsignedWord
import org.graalvm.word.WordFactory

/**
 * 一次 native 调用期间的临时内存作用域。
 *
 * 这里登记的 C 分配和 C 字符串，在 [close] 时统一释放；调用方只需要一个
 * try/finally，不再手写每一对 malloc/free。
 *
 * 关键限制：**Word 类型不能放进 Java 集合**。它会被装箱成 Object，
 * native-image 会报 "Expected Object but got Word"。所以这里只保存
 * `rawValue()` 的 long，释放时再用 [WordFactory.pointer] 还原成指针。
 */


class NativeArena : AutoCloseable {

    private val allocs = ArrayList<Long>()
    private val strings = ArrayList<NativeString>()

    /** 分配一个已清零的块，大小由调用方给出（见 [callocStruct]）。 */
    fun <T : PointerBase> calloc(size: UnsignedWord): T {
        val block = UnmanagedMemory.calloc<T>(size)
        allocs.add(block.rawValue())
        return block
    }

    /**
     * 分配任意字节数，返回类型由调用方指定：
     * `CIntPointer`（4 字节 out 参数）、`WordPointer`（指针数组）等。
     */
    fun <T : PointerBase> callocBytes(size: Long): T = calloc(WordFactory.unsigned(size))

    /** 分配 arena 持有的 C 字符串；[value] 在 arena.close() 前有效。 */
    fun allocString(value: String): NativeString {
        val nativeString = NativeString(CTypeConversion.toCString(value))
        strings.add(nativeString)
        return nativeString
    }

    /** 分配 [count] 个指针槽；内存归 arena 所有，槽初始为 NULL。 */
    fun allocPointerArray(count: Int): NativePointerArray {
        require(count >= 0) { "count must be >= 0" }

        if (count == 0) {
            return NativePointerArray(C_NULL(), 0)
        }

        val pointer = callocBytes<WordPointer>(
            NativeSize.getPointerBytes().toLong() * count
        )
        return NativePointerArray(pointer, count)
    }


    override fun close() {
        strings.forEach { it.release() }
        strings.clear()

        allocs.forEach { UnmanagedMemory.free(WordFactory.pointer(it)) }
        allocs.clear()
    }
}
