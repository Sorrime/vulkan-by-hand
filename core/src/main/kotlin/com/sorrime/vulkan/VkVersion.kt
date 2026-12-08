package com.sorrime.vulkan

/**
 * Vulkan 版本号编码（vkspec「Version Numbers」）：
 * major 占 22..31，minor 占 12..21，patch 占 0..11。
 */
private const val MAJOR_SHIFT = 22
private const val MINOR_SHIFT = 12
private const val PATCH_MASK = 0xfff

/** 对应 VK_VERSION_MAJOR。 */
fun versionMajor(version: Int): Int = version ushr MAJOR_SHIFT

/** 对应 VK_VERSION_MINOR。 */
fun versionMinor(version: Int): Int = (version ushr MINOR_SHIFT) and 0x3ff

/** 对应 VK_VERSION_PATCH。 */
fun versionPatch(version: Int): Int = version and PATCH_MASK

/** 对应 VK_MAKE_VERSION。 */
fun makeVersion(major: Int, minor: Int, patch: Int): Int =
    (major shl MAJOR_SHIFT) or (minor shl MINOR_SHIFT) or (patch and PATCH_MASK)

/** 显示用："1.4.363" */
fun formatVersion(version: Int): String =
    "${versionMajor(version)}.${versionMinor(version)}.${versionPatch(version)}"