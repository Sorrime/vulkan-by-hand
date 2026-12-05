package com.sorrime.vulkan

/**
 * 解码 `VK_VERSION_MAJOR/MINOR/PATCH` 打包出来的 32 位版本号。
 *
 * Vulkan 的版本号是 `major << 22 | minor << 12 | patch`，
 * 例如 `0x40416b` 对应 1.4.363。
 */
fun formatVersion(version: Int): String {
    val major = version ushr 22
    val minor = (version ushr 12) and 0x3ff
    val patch = version and 0xfff
    return "$major.$minor.$patch"
}
