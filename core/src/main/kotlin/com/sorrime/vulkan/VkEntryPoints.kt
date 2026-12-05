package com.sorrime.vulkan

import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.function.CFunction
import org.graalvm.nativeimage.c.function.CFunctionPointer
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CIntPointer
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer

/** VkResult vkCreateInstance(const VkInstanceCreateInfo*, const VkAllocationCallbacks*, VkInstance*) */
interface PFN_vkCreateInstance : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(createInfo: VkInstanceCreateInfo?, allocator: Pointer?, instance: WordPointer?): Int
}

/** void vkDestroyInstance(VkInstance, const VkAllocationCallbacks*) */
interface PFN_vkDestroyInstance : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(instance: Pointer?, allocator: Pointer?)
}

/** VkResult vkEnumerateInstanceExtensionProperties(const char*, uint32_t*, VkExtensionProperties*) */
interface PFN_vkEnumerateInstanceExtensionProperties : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(layerName: CCharPointer?, count: CIntPointer?, properties: VkExtensionProperties?): Int
}

/** VkResult vkEnumerateInstanceLayerProperties(uint32_t*, VkLayerProperties*) */
interface PFN_vkEnumerateInstanceLayerProperties : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(count: CIntPointer?, properties: VkLayerProperties?): Int
}

/** VkResult vkEnumerateInstanceVersion(uint32_t*) */
interface PFN_vkEnumerateInstanceVersion : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(version: CIntPointer?): Int
}

/**
 * 加载 libvulkan 并取入口函数。
 *
 * dlsym 返回的是裸地址，而 Pointer -> 函数指针接口的强转会生成 checkcast 被
 * native-image 拒绝；所以每个入口都声明一个返回类型恰好的 dlsym 包装。
 */
@CContext(VkDirectives::class)
object VkEntryPoints {

    @JvmStatic
    @CFunction("dlopen")
    external fun dlopen(file: CCharPointer?, flags: Int): Pointer

    @JvmStatic
    @CFunction("dlsym")
    external fun createInstance(library: Pointer, name: CCharPointer?): PFN_vkCreateInstance

    @JvmStatic
    @CFunction("dlsym")
    external fun destroyInstance(library: Pointer, name: CCharPointer?): PFN_vkDestroyInstance

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceExtensionProperties(library: Pointer, name: CCharPointer?): PFN_vkEnumerateInstanceExtensionProperties

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceLayerProperties(library: Pointer, name: CCharPointer?): PFN_vkEnumerateInstanceLayerProperties

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceVersion(library: Pointer, name: CCharPointer?): PFN_vkEnumerateInstanceVersion
}
