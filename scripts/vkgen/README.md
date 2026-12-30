# vkgen

一个**缩窄版**的 `vk.xml` → Kotlin 生成器。它不是完整 Vulkan 绑定生成器。

## 为什么不用全量生成

项目约定是“不做完整 Vulkan 绑定”。这里只从 allowlist 的根命令出发，生成这些命令以及递归依赖到的 struct 和常量：

- `@CStruct` / `@CField` / `@CFieldAddress`
- `@CFunctionPointer` / `@InvokeCFunctionPointer`
- typed `dlsym` 包装
- `@CConstant` 访问器

不生成：extension 加载、dispatch table、union、bitfield、平台类型、完整枚举/命令集。

## 用法

需要 Kotlin 编译器和 JDK 25。项目本身没有把生成器接入 Gradle；可以在 IDE 里直接运行
`VkGen.kt` 的 `main`，或手动编译：

```bash
kotlinc scripts/vkgen/VkGen.kt -include-runtime -d /tmp/vkgen.jar
$JAVA_HOME/bin/java -cp /tmp/vkgen.jar VkGen \
  /usr/share/vulkan/registry/vk.xml \
  scripts/vkgen/physical-device.allowlist \
  core/src/main/kotlin/com/sorrime/vulkan/generated/PhysicalDevice.kt \
  VkPhysicalDevice
```

生成结果应提交；allowlist 改变后重新生成并提交。不要把生成器接进 Gradle 插件。

## allowlist 格式

```text
command vkGetPhysicalDeviceProperties
struct  VkPhysicalDeviceProperties
enums   VkPhysicalDeviceType
```

- `command`：根命令，生成函数指针接口和 `dlsym` 包装；
- `struct`：额外的根 struct（通常不需要，命令会递归带入）；
- `enums`：该 enum group 的所有值生成 `@CConstant` 函数。

`physical-device.allowlist` 目前只覆盖 `Drawing a triangle / Setup / Physical devices and queue families` 需要的三个命令。

## 当前限制

- 只支持 64 位目标；`size_t` / `VkDeviceSize` 映射为 `Long`；
- handle 映射为 `Pointer`，指针数组映射为 `WordPointer`；
- 指针参数按 C 类型映射为 `C*Pointer` 或 struct 接口，`void*` 映射为 `Pointer`；
- 生成的结构体只包含 allowlist 依赖到的字段；数组字段只生成读指针访问器；
- 不支持函数指针字段、union、bitfield、嵌套指针数组；
- `@CConstant` 依赖系统安装的 Vulkan 头文件，构建时由 native-image 求值。

Native-image 构建时会用真实 `vulkan.h` 生成 `offsetof`/`sizeof` 查询；Kotlin 编译通过不等于 native 字段布局已验证。
