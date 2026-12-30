package com.sorrime.vulkan

import com.sorrime.vulkan.structs.VkExtensionProperties
import com.sorrime.vulkan.structs.VkInstanceCreateInfo
import com.sorrime.vulkan.structs.VkLayerProperties
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.function.CFunction
import org.graalvm.nativeimage.c.function.CFunctionPointer
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CIntPointer
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer

/** VkResult vkCreateInstance(const VkInstanceCreateInfo*, const VkAllocationCallbacks*, VkInstance*) */
interface vkCreateInstance : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(createInfo: VkInstanceCreateInfo?, allocator: Pointer?, instance: WordPointer?): Int
}

/** void vkDestroyInstance(VkInstance, const VkAllocationCallbacks*) */
interface vkDestroyInstance : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(instance: Pointer?, allocator: Pointer?)
}

/** VkResult vkEnumerateInstanceExtensionProperties(const char*, uint32_t*, VkExtensionProperties*) */
interface vkEnumerateInstanceExtensionProperties : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(layerName: CCharPointer?, count: CIntPointer?, properties: VkExtensionProperties?): Int
}

/** VkResult vkEnumerateInstanceLayerProperties(uint32_t*, VkLayerProperties*) */
interface vkEnumerateInstanceLayerProperties : CFunctionPointer {
    @InvokeCFunctionPointer
    fun invoke(count: CIntPointer?, properties: VkLayerProperties?): Int
}

/** VkResult vkEnumerateInstanceVersion(uint32_t*) */
interface vkEnumerateInstanceVersion : CFunctionPointer {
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
    //TODO 为什么要设计入口函数,dlopen好像重复了
    @JvmStatic
    @CFunction("dlopen")
    external fun dlopen(file: CCharPointer?, flags: Int): Pointer

    @JvmStatic
    @CFunction("dlsym")
    external fun createInstance(library: Pointer, name: CCharPointer?): vkCreateInstance

    @JvmStatic
    @CFunction("dlsym")
    external fun destroyInstance(library: Pointer, name: CCharPointer?): vkDestroyInstance

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceExtensionProperties(library: Pointer, name: CCharPointer?): vkEnumerateInstanceExtensionProperties

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceLayerProperties(library: Pointer, name: CCharPointer?): vkEnumerateInstanceLayerProperties

    @JvmStatic
    @CFunction("dlsym")
    external fun enumerateInstanceVersion(library: Pointer, name: CCharPointer?): vkEnumerateInstanceVersion
}
