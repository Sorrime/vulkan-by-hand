package com.sorrime.vulkan

import com.sorrime.vulkan.ptr.NativeScope
import com.sorrime.vulkan.ptr.callocArray
import com.sorrime.vulkan.ptr.callocStruct
import com.sorrime.vulkan.ptr.nullWord
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CIntPointer
import org.graalvm.nativeimage.c.type.CTypeConversion
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer

/**
 * 一个已创建的 VkInstance 及其入口函数。
 *
 * 用完必须 [close]，否则 instance 泄漏。libvulkan 的 dlopen 句柄随进程结束回收，
 * 这里不 dlclose。
 */
class Vulkan internal constructor(
    private val instance: Pointer,
    private val api: InstanceApi,
    val loaderVersion: Int,
    val validationEnabled: Boolean,
) : AutoCloseable {

    override fun close() {
        api.destroyInstance.invoke(instance, nullWord<Pointer>())
    }

    /** 两级调用：先问数量，再按数量分配数组填充。 */
    fun extensions(): List<String> {
        val scope = NativeScope()
        try {
            val count = scope.callocBytes<CIntPointer>(4)
            val noLayerName = nullWord<CCharPointer>()
            val noProperties = nullWord<VkExtensionProperties>()

            checkResult(
                api.enumerateExtensions.invoke(noLayerName, count, noProperties),
                "vkEnumerateInstanceExtensionProperties(count)",
            )
            val countValue = count.read()
            if (countValue <= 0) {
                return emptyList()
            }

            val array = scope.callocArray<VkExtensionProperties>(countValue)
            count.write(countValue)
            checkResult(
                api.enumerateExtensions.invoke(noLayerName, count, array),
                "vkEnumerateInstanceExtensionProperties(fill)",
            )

            val names = ArrayList<String>(countValue)
            var index = 0
            while (index < countValue) {
                names.add(CTypeConversion.toJavaString(array.addressOf(index).extensionName()))
                index++
            }
            return names
        } finally {
            scope.close()
        }
    }

    /** 同上，针对 VkLayerProperties。validation layer 是否可用就看这里。 */
    fun layers(): List<String> {
        val scope = NativeScope()
        try {
            val count = scope.callocBytes<CIntPointer>(4)
            val noProperties = nullWord<VkLayerProperties>()

            checkResult(
                api.enumerateLayers.invoke(count, noProperties),
                "vkEnumerateInstanceLayerProperties(count)",
            )
            val countValue = count.read()
            if (countValue <= 0) {
                return emptyList()
            }

            val array = scope.callocArray<VkLayerProperties>(countValue)
            count.write(countValue)
            checkResult(
                api.enumerateLayers.invoke(count, array),
                "vkEnumerateInstanceLayerProperties(fill)",
            )

            val names = ArrayList<String>(countValue)
            var index = 0
            while (index < countValue) {
                names.add(CTypeConversion.toJavaString(array.addressOf(index).layerName()))
                index += 1
            }
            return names
        } finally {
            scope.close()
        }
    }

    private fun checkResult(result: Int, what: String) {
        if (result != VkConstants.vkSuccess()) {
            throw IllegalStateException("$what failed, VkResult=$result")
        }
    }
}

/** instance 生命周期内需要保留的函数指针。 */
internal class InstanceApi(
    val destroyInstance: PFN_vkDestroyInstance,
    val enumerateExtensions: PFN_vkEnumerateInstanceExtensionProperties,
    val enumerateLayers: PFN_vkEnumerateInstanceLayerProperties,
)

object VulkanLoader {

    private const val RTLD_NOW = 2
    private const val LIBRARY = "libvulkan.so.1"

    fun open(appName: String = "vulkan-by-hand", validation: Boolean = true): Vulkan {
        val library = openLibrary()

        val scope = NativeScope()
        try {
            val loaderVersion = queryLoaderVersion(library, scope)
            val createInstance = lookupCreateInstance(library, scope)
            val destroyInstance = lookupDestroyInstance(library, scope)
            val enumerateExtensions = lookupEnumerateExtensions(library, scope)
            val enumerateLayers = lookupEnumerateLayers(library, scope)

            val appInfo = scope.callocStruct<VkApplicationInfo>()
            val createInfo = scope.callocStruct<VkInstanceCreateInfo>()
            val instanceOut = scope.callocBytes<WordPointer>(8)
            val layerNames = scope.callocPointerArray(1)

            val noChain = nullWord<Pointer>()
            val noAllocator = nullWord<Pointer>()
            val noLayerNames = nullWord<WordPointer>()

            val applicationName = scope.string(appName)
            val engineName = scope.string("vulkan-by-hand")
            val validationLayer = scope.string("VK_LAYER_KHRONOS_validation")

            // ppEnabledLayerNames 是 const char* const*：先放指针，再交出数组首地址
            layerNames.write(0, validationLayer.ptr)

            appInfo.sType(VkConstants.structureTypeApplicationInfo())
            appInfo.pNext(noChain)
            appInfo.applicationName(applicationName.ptr)
            appInfo.applicationVersion(1)
            appInfo.engineName(engineName.ptr)
            appInfo.engineVersion(1)
            appInfo.apiVersion(VkConstants.apiVersion10())

            createInfo.sType(VkConstants.structureTypeInstanceCreateInfo())
            createInfo.pNext(noChain)
            createInfo.flags(0)
            createInfo.applicationInfo(appInfo)
            createInfo.enabledLayerCount(if (validation) 1 else 0)
            createInfo.enabledLayerNames(if (validation) layerNames else noLayerNames)
            createInfo.enabledExtensionCount(0)
            createInfo.enabledExtensionNames(noLayerNames)

            val result = createInstance.invoke(createInfo, noAllocator, instanceOut)
            if (result == VkConstants.errorLayerNotPresent()) {
                throw IllegalStateException("VK_LAYER_KHRONOS_validation 未安装，请装 vulkan-validation-layers")
            }
            if (result != VkConstants.vkSuccess()) {
                throw IllegalStateException("vkCreateInstance failed, VkResult=$result")
            }

            val instance = instanceOut.read<Pointer>()
            return Vulkan(
                instance = instance,
                api = InstanceApi(destroyInstance, enumerateExtensions, enumerateLayers),
                loaderVersion = loaderVersion,
                validationEnabled = validation,
            )
        } finally {
            scope.close()
        }
    }

    private fun openLibrary(): Pointer {
        val scope = NativeScope()
        try {
            val handle = VkEntryPoints.dlopen(scope.string(LIBRARY).ptr, RTLD_NOW)
            if (handle.isNull) {
                throw IllegalStateException("dlopen($LIBRARY) failed")
            }
            return handle
        } finally {
            scope.close()
        }
    }

    private fun queryLoaderVersion(library: Pointer, scope: NativeScope): Int {
        val function = VkEntryPoints.enumerateInstanceVersion(
            library,
            scope.string("vkEnumerateInstanceVersion").ptr,
        )
        val versionOut = scope.callocBytes<CIntPointer>(4)
        val result = function.invoke(versionOut)
        return if (result == VkConstants.vkSuccess()) versionOut.read() else 0
    }

    // dlsym 的返回类型必须是具体的函数指针接口（见 AGENTS §7：不能强转），
    // 所以每个入口保留一个五行的 typed lookup。

    private fun lookupCreateInstance(library: Pointer, scope: NativeScope): PFN_vkCreateInstance =
        VkEntryPoints.createInstance(library, scope.string("vkCreateInstance").ptr)

    private fun lookupDestroyInstance(library: Pointer, scope: NativeScope): PFN_vkDestroyInstance =
        VkEntryPoints.destroyInstance(library, scope.string("vkDestroyInstance").ptr)

    private fun lookupEnumerateExtensions(library: Pointer, scope: NativeScope): PFN_vkEnumerateInstanceExtensionProperties =
        VkEntryPoints.enumerateInstanceExtensionProperties(library, scope.string("vkEnumerateInstanceExtensionProperties").ptr)

    private fun lookupEnumerateLayers(library: Pointer, scope: NativeScope): PFN_vkEnumerateInstanceLayerProperties =
        VkEntryPoints.enumerateInstanceLayerProperties(library, scope.string("vkEnumerateInstanceLayerProperties").ptr)
}
