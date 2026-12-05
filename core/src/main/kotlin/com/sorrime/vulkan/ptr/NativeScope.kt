package com.sorrime.vulkan.ptr

import org.graalvm.nativeimage.UnmanagedMemory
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
class NativeScope : AutoCloseable {

    private val blocks = ArrayList<Long>()
    private val strings = ArrayList<CString>()

    /** 分配一个已清零的块，大小由调用方给出（见 [callocStruct]）。 */
    fun <T : PointerBase> calloc(size: UnsignedWord): T {
        val block = UnmanagedMemory.calloc<T>(size)
        blocks.add(block.rawValue())
        return block
    }

    /**
     * 分配任意字节数，返回类型由调用方指定：
     * `CIntPointer`（4 字节 out 参数）、`WordPointer`（指针数组）等。
     */
    fun <T : PointerBase> callocBytes(size: Long): T = calloc(WordFactory.unsigned(size))

    /** `const char* const*` 这类指针数组，每个元素 8 字节。 */
    fun callocPointerArray(count: Int): WordPointer = callocBytes<WordPointer>(8L * count)

    /** 把 Kotlin String 转成 NUL 结尾的 C 字符串，存活到 scope 关闭。 */
    fun string(value: String): CString {
        val cString = CString.of(value)
        strings.add(cString)
        return cString
    }

    override fun close() {
        strings.forEach { it.close() }
        strings.clear()

        // 逆序释放，和 C 里手写 free 的顺序一致，便于阅读
        var index = blocks.size - 1
        while (index >= 0) {
            UnmanagedMemory.free(WordFactory.pointer<PointerBase>(blocks[index]))
            index -= 1
        }
        blocks.clear()
    }
}
