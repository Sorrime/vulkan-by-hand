@file:JvmName("VkGen")

import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.system.exitProcess
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * A deliberately narrow vk.xml -> Kotlin generator.
 *
 * It reads one allowlist and generates:
 *   - @CStruct interfaces reachable from the allowlisted commands
 *   - @CFunctionPointer interfaces for the allowlisted commands
 *   - typed dlsym wrappers for the allowlisted commands
 *   - @CConstant accessors for the allowlisted enum groups
 *
 * It is not a full Vulkan binding generator. It does not generate extension
 * loading, dispatch tables, unions, bitfields, or platform types.
 *
 * Usage:
 *   kotlinc scripts/vkgen/VkGen.kt -include-runtime -d /tmp/vkgen.jar
 *   java -cp /tmp/vkgen.jar VkGen \
 *     /usr/share/vulkan/registry/vk.xml \
 *     scripts/vkgen/physical-device.allowlist \
 *     core/src/main/kotlin/com/sorrime/vulkan/generated/PhysicalDevice.kt \
 *     VkPhysicalDevice
 */

private const val PACKAGE = "com.sorrime.vulkan.generated"

fun main(args: Array<String>) {
    if (args.size !in 3..4) {
        System.err.println("usage: java -jar vkgen.jar <vk.xml> <allowlist> <output.kt> [ObjectPrefix]")
        exitProcess(2)
    }

    val xmlPath = Path.of(args[0])
    val allowlistPath = Path.of(args[1])
    val outputPath = Path.of(args[2])
    val prefix = if (args.size == 4) args[3] else "VkPhysicalDevice"

    val registry = parseRegistry(xmlPath)
    val allowlist = parseAllowlist(allowlistPath)

    validateAllowlist(registry, allowlist)

    val structNames = collectStructs(registry, allowlist)

    val code = emit(registry, allowlist, structNames, prefix, xmlPath, allowlistPath)

    outputPath.parent?.let { Files.createDirectories(it) }
    Files.writeString(outputPath, code)
    println("generated $outputPath")
    println("  structs: ${structNames.size}")
    println("  commands: ${allowlist.commands.size}")
    println("  enum groups: ${allowlist.enums.size}")
}

// ------------------------------------------------------------------
// Model
// ------------------------------------------------------------------

private data class Member(
    val name: String,
    val type: String,
    val pointers: Int,
    val array: Boolean,
)

private data class Param(
    val name: String,
    val type: String,
    val pointers: Int,
)

private data class Command(
    val name: String,
    val returnType: String,
    val returnPointers: Int,
    val params: List<Param>,
)

private class Registry {
    val structs: MutableMap<String, List<Member>> = linkedMapOf()
    val commands: MutableMap<String, Command> = linkedMapOf()
    val enumGroups: MutableMap<String, List<String>> = linkedMapOf()
    val handles: MutableSet<String> = linkedSetOf()
    val enums: MutableSet<String> = linkedSetOf()
    val bitmasks: MutableSet<String> = linkedSetOf()
}

private data class Allowlist(
    val commands: List<String>,
    val enums: List<String>,
    val structs: List<String>,
)

// ------------------------------------------------------------------
// XML parsing
// ------------------------------------------------------------------

private fun parseRegistry(xmlPath: Path): Registry {
    val factory = DocumentBuilderFactory.newInstance()
    factory.isNamespaceAware = false
    val document: Document = factory.newDocumentBuilder().parse(xmlPath.toFile())
    val registryElement = document.documentElement
    val registry = Registry()

    for (typesElement in registryElement.children("types")) {
        for (typeElement in typesElement.children("type")) {
            val api = typeElement.getAttribute("api")
            if (api.isNotEmpty() && "vulkan" !in api) {
                continue
            }

            val category = typeElement.getAttribute("category")
            val name = typeName(typeElement)
            if (name.isEmpty()) {
                continue
            }

            when (category) {
                "struct" -> {
                    val members = mutableListOf<Member>()
                    for (memberElement in typeElement.children("member")) {
                        val memberName = directChildText(memberElement, "name")
                        val memberType = directChildText(memberElement, "type")
                        if (memberName.isEmpty() || memberType.isEmpty()) {
                            continue
                        }
                        val text = memberElement.textContent
                        val pointers = countChar(text, '*')
                        val array = text.contains("[") && text.contains("]")
                        members.add(Member(memberName, memberType, pointers, array))
                    }
                    if (members.isNotEmpty()) {
                        registry.structs[name] = members
                    }
                }
                "handle" -> registry.handles.add(name)
                "enum" -> registry.enums.add(name)
                "bitmask" -> registry.bitmasks.add(name)
                else -> {
                    // basetype/define/funcpointer/etc. are handled by the
                    // explicit type map below, or are outside this generator.
                }
            }
        }
    }

    for (enumsElement in registryElement.children("enums")) {
        val name = enumsElement.getAttribute("name")
        if (name.isEmpty()) {
            continue
        }
        val values = mutableListOf<String>()
        for (enumElement in enumsElement.children("enum")) {
            val enumName = enumElement.getAttribute("name")
            if (enumName.isNotEmpty()) {
                values.add(enumName)
            }
        }
        if (values.isNotEmpty()) {
            registry.enumGroups[name] = values
        }
    }

    for (commandsElement in registryElement.children("commands")) {
        for (commandElement in commandsElement.children("command")) {
            val proto = firstChild(commandElement, "proto") ?: continue
            val name = directChildText(proto, "name")
            val returnType = directChildText(proto, "type")
            if (name.isEmpty() || returnType.isEmpty()) {
                continue
            }

            val returnPointers = countChar(proto.textContent, '*')
            val params = mutableListOf<Param>()
            for (paramElement in commandElement.children("param")) {
                val paramName = directChildText(paramElement, "name")
                val paramType = directChildText(paramElement, "type")
                if (paramName.isEmpty() || paramType.isEmpty()) {
                    continue
                }
                params.add(
                    Param(
                        paramName,
                        paramType,
                        countChar(paramElement.textContent, '*'),
                    ),
                )
            }
            registry.commands[name] = Command(name, returnType, returnPointers, params)
        }
    }

    return registry
}

private fun typeName(typeElement: Element): String {
    val name = typeElement.getAttribute("name")
    if (name.isNotEmpty()) {
        return name
    }
    return directChildText(typeElement, "name")
}

private fun Element.children(tag: String): List<Element> {
    val result = mutableListOf<Element>()
    var node: Node? = firstChild
    while (node != null) {
        if (node is Element && node.tagName == tag) {
            result.add(node)
        }
        node = node.nextSibling
    }
    return result
}

private fun firstChild(parent: Element, tag: String): Element? {
    var node: Node? = parent.firstChild
    while (node != null) {
        if (node is Element && node.tagName == tag) {
            return node
        }
        node = node.nextSibling
    }
    return null
}

private fun directChildText(parent: Element, tag: String): String =
    firstChild(parent, tag)?.textContent?.trim() ?: ""

private fun countChar(text: String, needle: Char): Int = text.count { it == needle }

// ------------------------------------------------------------------
// Allowlist
// ------------------------------------------------------------------

private fun parseAllowlist(path: Path): Allowlist {
    val commands = mutableListOf<String>()
    val enums = mutableListOf<String>()
    val structs = mutableListOf<String>()

    for (rawLine in Files.readAllLines(path)) {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) {
            continue
        }
        val parts = line.split(Regex("\\s+"), limit = 2)
        if (parts.size != 2) {
            throw IllegalArgumentException("bad allowlist line (expected '<kind> <name>'): $rawLine")
        }
        when (parts[0]) {
            "command" -> commands.add(parts[1])
            "enums", "enum" -> enums.add(parts[1])
            "struct" -> structs.add(parts[1])
            else -> throw IllegalArgumentException("unknown allowlist kind '${parts[0]}' in: $rawLine")
        }
    }

    return Allowlist(commands, enums, structs)
}

private fun validateAllowlist(registry: Registry, allowlist: Allowlist) {
    for (command in allowlist.commands) {
        if (!registry.commands.containsKey(command)) {
            throw IllegalArgumentException("vk.xml has no command: $command")
        }
    }
    for (enumGroup in allowlist.enums) {
        if (!registry.enumGroups.containsKey(enumGroup)) {
            throw IllegalArgumentException("vk.xml has no enum group: $enumGroup")
        }
    }
    for (struct in allowlist.structs) {
        if (!registry.structs.containsKey(struct)) {
            throw IllegalArgumentException("vk.xml has no struct: $struct")
        }
    }
}

// ------------------------------------------------------------------
// Type collection
// ------------------------------------------------------------------

private fun collectStructs(registry: Registry, allowlist: Allowlist): Set<String> {
    val needed = linkedSetOf<String>()
    val pending = mutableListOf<String>()

    for (struct in allowlist.structs) {
        if (needed.add(struct)) {
            pending.add(struct)
        }
    }

    for (commandName in allowlist.commands) {
        val command = registry.commands.getValue(commandName)
        addStructType(registry, command.returnType, needed, pending)
        for (param in command.params) {
            addStructType(registry, param.type, needed, pending)
        }
    }

    while (pending.isNotEmpty()) {
        val structName = pending.removeAt(pending.lastIndex)
        for (member in registry.structs.getValue(structName)) {
            addStructType(registry, member.type, needed, pending)
        }
    }

    return needed
}

private fun addStructType(
    registry: Registry,
    type: String,
    needed: MutableSet<String>,
    pending: MutableList<String>,
) {
    if (registry.structs.containsKey(type) && needed.add(type)) {
        pending.add(type)
    }
}

// ------------------------------------------------------------------
// Emission
// ------------------------------------------------------------------

private fun emit(
    registry: Registry,
    allowlist: Allowlist,
    structNames: Set<String>,
    prefix: String,
    xmlPath: Path,
    allowlistPath: Path,
): String {
    val out = StringBuilder()

    out.append("// GENERATED FILE — DO NOT EDIT.\n")
    out.append("// Generated by scripts/vkgen/VkGen.kt from ").append(xmlPath).append("\n")
    out.append("// Allowlist: ").append(allowlistPath).append("\n")
    out.append("//\n")
    out.append("// Scope: only the types/commands selected by the allowlist and their\n")
    out.append("// recursively reachable structs. This is intentionally not a full Vulkan binding.\n\n")
    out.append("package ").append(PACKAGE).append("\n\n")
    out.append(imports())
    out.append("\n")

    for (structName in structNames.sorted()) {
        out.append(emitStruct(registry, structName))
        out.append("\n")
    }

    for (commandName in allowlist.commands) {
        out.append(emitFunctionPointer(registry, registry.commands.getValue(commandName)))
        out.append("\n")
    }

    out.append(emitEntryPoints(allowlist, prefix))
    out.append("\n")
    out.append(emitConstants(registry, allowlist, prefix))
    return out.toString()
}

private fun imports(): String = """
import com.sorrime.vulkan.DlDirectives
import com.sorrime.vulkan.VkDirectives
import org.graalvm.nativeimage.c.CContext
import org.graalvm.nativeimage.c.constant.CConstant
import org.graalvm.nativeimage.c.function.CFunction
import org.graalvm.nativeimage.c.function.CFunctionPointer
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer
import org.graalvm.nativeimage.c.struct.CField
import org.graalvm.nativeimage.c.struct.CFieldAddress
import org.graalvm.nativeimage.c.struct.CStruct
import org.graalvm.nativeimage.c.type.CCharPointer
import org.graalvm.nativeimage.c.type.CDoublePointer
import org.graalvm.nativeimage.c.type.CFloatPointer
import org.graalvm.nativeimage.c.type.CIntPointer
import org.graalvm.nativeimage.c.type.CLongPointer
import org.graalvm.nativeimage.c.type.CShortPointer
import org.graalvm.nativeimage.c.type.WordPointer
import org.graalvm.word.Pointer
import org.graalvm.word.PointerBase
""".trimIndent() + "\n"

private fun emitStruct(registry: Registry, structName: String): String {
    val members = registry.structs.getValue(structName)
    val out = StringBuilder()

    out.append("@CContext(VkDirectives::class)\n")
    out.append("@CStruct(\"").append(structName).append("\")\n")
    out.append("interface ").append(structName).append(" : PointerBase {\n\n")

    for (member in members) {
        val field = member.name

        if (member.array) {
            val returnType = pointerType(registry, member.type)
            out.append("    @CFieldAddress(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(): ")
                .append(returnType).append("\n\n")
        } else if (registry.structs.containsKey(member.type)) {
            // A nested struct field is a value in C. @CFieldAddress gives
            // us a view to that value; the field itself is not copied.
            out.append("    @CFieldAddress(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(): ")
                .append(member.type).append("\n\n")
        } else if (member.pointers > 0) {
            val type = pointerType(registry, member.type)
            out.append("    @CField(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(): ")
                .append(type).append("\n\n")
            out.append("    @CField(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(value: ")
                .append(type).append(")\n\n")
        } else {
            val type = scalarType(registry, member.type)
            out.append("    @CField(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(): ")
                .append(type).append("\n\n")
            out.append("    @CField(\"").append(field).append("\")\n")
            out.append("    fun ").append(field).append("(value: ")
                .append(type).append(")\n\n")
        }
    }

    out.append("    /** 把指针当作 C 数组使用：array.addressOf(i) == C 的 array[i]。 */\n")
    out.append("    fun addressOf(index: Int): ").append(structName).append("\n")
    out.append("}\n")
    return out.toString()
}

private fun emitFunctionPointer(registry: Registry, command: Command): String {
    val out = StringBuilder()

    out.append("interface ").append(command.name).append(" : CFunctionPointer {\n")
    out.append("    @InvokeCFunctionPointer\n")
    out.append("    fun invoke")
    if (command.params.isEmpty()) {
        out.append("()")
    } else {
        out.append("(\n")
        for (i in command.params.indices) {
            val param = command.params[i]
            val type = paramType(registry, param)
            out.append("        ").append(param.name).append(": ").append(type)
            if (i + 1 < command.params.size) {
                out.append(",")
            }
            out.append("\n")
        }
        out.append("    )")
    }

    val returnType = scalarType(registry, command.returnType)
    if (returnType != "Unit") {
        out.append(": ").append(returnType)
    }
    out.append("\n")
    out.append("}\n")
    return out.toString()
}

private fun emitEntryPoints(allowlist: Allowlist, prefix: String): String {
    val out = StringBuilder()
    out.append("@CContext(DlDirectives::class)\n")
    out.append("object ").append(prefix).append("EntryPoints {\n\n")

    for (commandName in allowlist.commands) {
        out.append("    @JvmStatic\n")
        out.append("    @CFunction(\"dlsym\")\n")
        out.append("    external fun ").append(methodName(commandName))
            .append("(library: Pointer, name: CCharPointer): ")
            .append(commandName).append("\n\n")
    }

    out.append("}\n")
    return out.toString()
}

private fun emitConstants(registry: Registry, allowlist: Allowlist, prefix: String): String {
    val out = StringBuilder()
    out.append("@CContext(VkDirectives::class)\n")
    out.append("object ").append(prefix).append("Constants {\n\n")

    for (enumGroup in allowlist.enums) {
        for (value in registry.enumGroups.getValue(enumGroup)) {
            out.append("    @JvmStatic\n")
            out.append("    @CConstant(\"").append(value).append("\")\n")
            out.append("    external fun ").append(constantMethod(value))
                .append("(): Int\n\n")
        }
    }

    out.append("}\n")
    return out.toString()
}

// ------------------------------------------------------------------
// Type mapping
// ------------------------------------------------------------------

private fun paramType(registry: Registry, param: Param): String =
    if (param.pointers > 0) {
        pointerType(registry, param.type)
    } else {
        scalarType(registry, param.type)
    }

private fun scalarType(registry: Registry, type: String): String = when (type) {
    "void" -> "Unit"
    "char", "uint8_t", "int8_t" -> "Byte"
    "uint16_t", "int16_t" -> "Short"
    "uint32_t", "int32_t", "VkBool32", "VkFlags" -> "Int"
    "uint64_t", "int64_t", "VkDeviceSize", "size_t" -> "Long"
    "float" -> "Float"
    "double" -> "Double"
    else -> when {
        registry.enums.contains(type) || registry.bitmasks.contains(type) -> "Int"
        registry.handles.contains(type) -> "Pointer"
        registry.structs.containsKey(type) -> type
        else -> throw IllegalArgumentException("unsupported scalar type: $type")
    }
}

private fun pointerType(registry: Registry, type: String): String = when (type) {
    "char", "uint8_t" -> "CCharPointer"
    "float" -> "CFloatPointer"
    "double" -> "CDoublePointer"
    "uint16_t", "int16_t" -> "CShortPointer"
    "uint32_t", "int32_t", "VkBool32" -> "CIntPointer"
    "uint64_t", "int64_t", "VkDeviceSize", "size_t" -> "CLongPointer"
    "void" -> "Pointer"
    else -> when {
        registry.handles.contains(type) -> "WordPointer"
        registry.structs.containsKey(type) -> type
        registry.enums.contains(type) || registry.bitmasks.contains(type) -> "CIntPointer"
        else -> throw IllegalArgumentException("unsupported pointer type: $type")
    }
}

private fun methodName(command: String): String {
    val name = if (command.startsWith("vk")) command.substring(2) else command
    if (name.isEmpty()) {
        return command
    }
    return name[0].lowercaseChar() + name.substring(1)
}

private fun constantMethod(cName: String): String {
    val parts = cName.lowercase(Locale.ROOT).split("_")
    val out = StringBuilder()
    for (part in parts) {
        if (part.isEmpty()) {
            continue
        }
        if (out.isEmpty()) {
            out.append(part)
        } else {
            out.append(part[0].uppercaseChar()).append(part.substring(1))
        }
    }
    return out.toString()
}
