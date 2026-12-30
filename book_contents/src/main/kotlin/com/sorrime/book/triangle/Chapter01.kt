package com.sorrime.book.triangle

import com.sorrime.vulkan.DlConstants
import com.sorrime.vulkan.VkConstants
import com.sorrime.vulkan.VkEntryPoints
import com.sorrime.vulkan.memory.C_NULL
import com.sorrime.vulkan.memory.NativeArena
import com.sorrime.vulkan.memory.callocArray
import com.sorrime.vulkan.memory.callocStruct
import com.sorrime.vulkan.structs.VkApplicationInfo
import com.sorrime.vulkan.structs.VkExtensionProperties
import com.sorrime.vulkan.structs.VkInstanceCreateInfo
import com.sorrime.vulkan.types.allocInt
import com.sorrime.vulkan.types.allocPointer
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CTypeConversion

fun main() {
    println("Hello Chapter 01!\n")

    if (System.getProperty("org.graalvm.nativeimage.imagecode") == null) {
        System.err.println("只能在 native image 里运行")
        return
    }
    Chapter01().run()
}

class Chapter01 {
    fun run() {
        NativeArena().use {
            arena ->
            val name = arena.allocString("libvulkan.so.1")
            val lib = VkEntryPoints.dlopen(name.pointer, DlConstants.rtldNow())
            println("lib = ${lib.rawValue().toString(16)}")
            val createInstance = VkEntryPoints.createInstance(
                lib,
                arena.allocString("vkCreateInstance").pointer
            )
            println("vkCreateInstance = 0x + ${createInstance.rawValue().toString(16)}")

            val appInfo = arena.callocStruct<VkApplicationInfo>()
            appInfo.sType(VkConstants.structureTypeApplicationInfo())
            appInfo.pNext(C_NULL())
            appInfo.applicationName(arena.allocString("Hello Triangle").pointer)
            appInfo.engineName(arena.allocString("No engine").pointer)
            appInfo.applicationVersion(1)   // 应用自己的版本号，Vulkan 不解释
            appInfo.engineVersion(1)
            appInfo.apiVersion(VkConstants.apiVersion10())

            println("appInfo.sType = " + appInfo.sType() + ", expect " + VkConstants.structureTypeApplicationInfo())

            val createInfo = arena.callocStruct<VkInstanceCreateInfo>()

            createInfo.sType(VkConstants.structureTypeApplicationInfo())
            createInfo.pNext(C_NULL())
            createInfo.flags(0)
            createInfo.applicationInfo(appInfo)
            createInfo.enabledExtensionCount(0)
            createInfo.enabledExtensionNames(C_NULL())
            createInfo.enabledLayerCount(0)
            createInfo.enabledLayerNames(C_NULL())

            val appInfoPtr = createInfo.applicationInfo()
            println("pApplicationInfo = 0x" + appInfoPtr.rawValue().toString(16))

            val instanceOut = arena.allocPointer()
            val result = createInstance.invoke(createInfo, C_NULL(), instanceOut.pointer)

            println("vkCreateInstance result = $result (expect 0)")
            check(result == VkConstants.vkSuccess()) { "vkCreateInstance failed: VkResult=$result" }

            val instance = instanceOut.value
            println("VkInstance = 0x" + instance.rawValue().toString(16))

            val enumerateExtensions = VkEntryPoints.enumerateInstanceExtensionProperties(
                lib,
                arena.allocString("vkEnumerateInstanceExtensionProperties").pointer,
            )

            val extensionCount = arena.allocInt()
            val noLayerName = C_NULL<CCharPointer>()
            val noProperties = C_NULL<VkExtensionProperties>()

            check(enumerateExtensions.invoke(noLayerName, extensionCount.pointer, noProperties) == VkConstants.vkSuccess())
            val total = extensionCount.value

            val extensions = arena.callocArray<VkExtensionProperties>(total)
            extensionCount.value = total
            check(enumerateExtensions.invoke(noLayerName, extensionCount.pointer, extensions) == VkConstants.vkSuccess())

            println("instance extensions: $total")
            for (index in 0 until total) {
                println("  - " + CTypeConversion.toJavaString(extensions.addressOf(index).extensionName()))
            }

            val destroyInstance = VkEntryPoints.destroyInstance(
                lib,
                arena.allocString("vkDestroyInstance").pointer,
            )

            destroyInstance.invoke(instance, C_NULL())
        }
    }
}