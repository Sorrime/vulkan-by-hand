package com.sorrime.vulkan

import com.sorrime.vulkan.structs.VkApplicationInfo
import com.sorrime.vulkan.structs.VkExtensionProperties
import com.sorrime.vulkan.structs.VkInstanceCreateInfo
import com.sorrime.vulkan.structs.VkLayerProperties
import com.sorrime.vulkan.ptr.NativeArena
import com.sorrime.vulkan.ptr.utils.callocArray
import com.sorrime.vulkan.ptr.utils.callocStruct
import com.sorrime.vulkan.ptr.utils.C_NULL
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
    private val library: VulkanLibrary,
    val validationEnabled: Boolean,
) : AutoCloseable {

    val loaderVersion: Int get() = library.loaderVersion

    override fun close() {
        library.destroyInstance.invoke(instance, C_NULL())
    }

    /** 两级调用：先问数量，再按数量分配数组填充。 */
    fun extensions(): List<String> {
        val scope = NativeArena()
        scope.use { scope ->
            val count = scope.callocBytes<CIntPointer>(4)
            val noLayerName = C_NULL<CCharPointer>()
            val noProperties = C_NULL<VkExtensionProperties>()

            checkResult(
                library.enumerateExtensions.invoke(noLayerName, count, noProperties),
                "vkEnumerateInstanceExtensionProperties(count)",
            )
            val countValue = count.read()
            if (countValue <= 0) {
                return emptyList()
            }

            val array = scope.callocArray<VkExtensionProperties>(countValue)
            count.write(countValue)
            checkResult(
                library.enumerateExtensions.invoke(noLayerName, count, array),
                "vkEnumerateInstanceExtensionProperties(fill)",
            )

            val names = ArrayList<String>(countValue)
            var index = 0
            while (index < countValue) {
                names.add(CTypeConversion.toJavaString(array.addressOf(index).extensionName()))
                index++
            }
            return names
        }
    }

    /** 同上，针对 VkLayerProperties。validation layer 是否可用就看这里。 */
    fun layers(): List<String> {
        val scope = NativeArena()
        scope.use { scope ->
            val count = scope.callocBytes<CIntPointer>(4)
            val noProperties = C_NULL<VkLayerProperties>()

            checkResult(
                library.enumerateLayers.invoke(count, noProperties),
                "vkEnumerateInstanceLayerProperties(count)",
            )
            val countValue = count.read()
            if (countValue <= 0) {
                return emptyList()
            }

            val array = scope.callocArray<VkLayerProperties>(countValue)
            count.write(countValue)
            checkResult(
                library.enumerateLayers.invoke(count, array),
                "vkEnumerateInstanceLayerProperties(fill)",
            )

            val names = ArrayList<String>(countValue)
            var index = 0
            while (index < countValue) {
                names.add(CTypeConversion.toJavaString(array.addressOf(index).layerName()))
                index += 1
            }
            return names
        }
    }

    private fun checkResult(result: Int, what: String) {
        if (result != VkConstants.vkSuccess()) {
            throw IllegalStateException("$what failed, VkResult=$result")
        }
    }
}

/**
 * 加载 libvulkan 后拿到的函数指针集合。
 *
 * [handle] 是 dlopen 返回的库句柄；这里不 dlclose，进程结束时由 OS 回收。
 */
internal class VulkanLibrary(
    val handle: Pointer,
    val loaderVersion: Int,
    val createInstance: vkCreateInstance,
    val destroyInstance: vkDestroyInstance,
    val enumerateExtensions: vkEnumerateInstanceExtensionProperties,
    val enumerateLayers: vkEnumerateInstanceLayerProperties,
)

object VulkanLoader {

    private const val RTLD_NOW = 2
    private const val LIBRARY = "libvulkan.so.1"

    fun open(appName: String = "vulkan-by-hand", validation: Boolean = true): Vulkan {
        val library = openLibrary()

        return NativeArena().use { scope ->
            val loaderVersion = queryLoaderVersion(library, scope)
            val createInstance = lookupCreateInstance(library, scope)
            val destroyInstance = lookupDestroyInstance(library, scope)
            val enumerateExtensions = lookupEnumerateExtensions(library, scope)
            val enumerateLayers = lookupEnumerateLayers(library, scope)

            val vulkanLibrary = VulkanLibrary(
                handle = library,
                loaderVersion = loaderVersion,
                createInstance = createInstance,
                destroyInstance = destroyInstance,
                enumerateExtensions = enumerateExtensions,
                enumerateLayers = enumerateLayers,
            )

            val appInfo = scope.callocStruct<VkApplicationInfo>()
            val createInfo = scope.callocStruct<VkInstanceCreateInfo>()
            val instanceOut = scope.callocBytes<WordPointer>(8)
            val layerNames = scope.callocPointerArray(1)

            val noChain = C_NULL<Pointer>()
            val noAllocator = C_NULL<Pointer>()
            val noLayerNames = C_NULL<WordPointer>()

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
            Vulkan(
                instance = instance,
                library = vulkanLibrary,
                validationEnabled = validation,
            )
        }
    }

    private fun openLibrary(): Pointer {
        val scope = NativeArena()
        scope.use { scope ->
            val handle = VkEntryPoints.dlopen(scope.string(LIBRARY).ptr, RTLD_NOW)
            if (handle.isNull) {
                throw IllegalStateException("dlopen($LIBRARY) failed")
            }
            return handle
        }
    }

    private fun queryLoaderVersion(library: Pointer, scope: NativeArena): Int {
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

    private fun lookupCreateInstance(library: Pointer, scope: NativeArena): vkCreateInstance =
        VkEntryPoints.createInstance(library, scope.string("vkCreateInstance").ptr)

    private fun lookupDestroyInstance(library: Pointer, scope: NativeArena): vkDestroyInstance =
        VkEntryPoints.destroyInstance(library, scope.string("vkDestroyInstance").ptr)

    private fun lookupEnumerateExtensions(library: Pointer, scope: NativeArena): vkEnumerateInstanceExtensionProperties =
        VkEntryPoints.enumerateInstanceExtensionProperties(library, scope.string("vkEnumerateInstanceExtensionProperties").ptr)

    private fun lookupEnumerateLayers(library: Pointer, scope: NativeArena): vkEnumerateInstanceLayerProperties =
        VkEntryPoints.enumerateInstanceLayerProperties(library, scope.string("vkEnumerateInstanceLayerProperties").ptr)
}
