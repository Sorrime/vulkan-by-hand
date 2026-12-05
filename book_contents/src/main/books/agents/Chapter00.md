# Chapter 00 · native-image 的 C 接口与 Word 原理

> **临时讲义 / provisional notes**
>
> 本文由 AI 辅助整理，基于当前仓库已经跑通的 Chapter 01 和 core 指针层。
> 它不是最终教程，作者之后会手写正式版；这里只负责把“为什么代码长这样”讲清楚。
>
> 代码行为来自 `results/logs/ch01-instance-v0-pointer.log` 和当前源码；
> 构建期机制来自 GraalVM 25.0.2 的源码/字节码，文中会给出来源。
> 文件放在 `book_contents/src/main/books/agents/`，不参与 Gradle 构建。

---

## 1. 本章能看到什么 / What you'll see

读完这一章，你应该能回答：

- 为什么 Kotlin 写一个 `external fun` 就能直接调 C，而不需要 JNI；
- `@CFunction`、`@CFunctionPointer`、`@InvokeCFunctionPointer`、`@CStruct`、`@CField` 各自负责什么；
- `org.graalvm.nativeimage.c.*` 里有什么，`org.graalvm.word.*` 又是干什么的；
- `Pointer`、`PointerBase`、`WordPointer`、`CIntPointer` 到底谁是谁；
- 为什么本项目用 `dlopen` / `dlsym` 找 Vulkan 函数，而不是给每个 Vulkan 函数写 `@CFunction`；
- 为什么 Word 类型不能放进 `ArrayList`、不能用 `null` 字面量、不能跨 lambda；
- 看到 `Expected Object but got Word` 时应该从哪里查。

这一章**不**创建 Vulkan 对象，也**不**教 Vulkan API 本身。

它解释的是：Chapter 01 的 `vkCreateInstance` 为什么能跑起来，以及那些看起来奇怪的 Kotlin 写法背后的约束。

---

## 2. 概念 / Concepts

### 2.0 本文环境 / Environment

| 项 | 版本 / 说明 |
|---|---|
| Java | 25 |
| GraalVM CE / native-image | 25.0.2 |
| Gradle | 9.9.3 |
| Kotlin | 2.4.21 |
| native-gradle-plugin | 1.1.20 |
| Vulkan loader | 1.4.363 |
| GPU / 驱动 | Intel Iris Xe / Mesa 26.2.6（见 `RESULTS.md`） |

这些是当前仓库实际验证过的版本；换版本要重新回归，尤其是 Kotlin 的 `external fun` 和 native-image 的 C 接口组合。

### 2.1 四层模型 / Four layers

把 native-image 调 C 拆成四层，后面就不会乱：

| 层 | 包 / artifact | 作用 | 本项目里的位置 |
|---|---|---|---|
| 描述层 | `org.graalvm.nativeimage.c.*`（`nativeimage`） | 告诉 native-image：这是 C 函数、C 结构体、C 常量 | `VkEntryPoints.kt`、`VkApplicationInfo.kt`、`VkInstanceCreateInfo.kt`、`VkConstants.kt` |
| 值层 | `org.graalvm.word.*`（`word`，传递依赖） | 在 Java/Kotlin 里表示机器字、地址、指针 | `NativeScope.kt`、`Layout.kt`、所有 `PFN_vk*` 接口 |
| 内存/转换层 | `org.graalvm.nativeimage` + `.c.type` | 分配 native 内存、字符串转换、`sizeof` | `NativeScope.kt`、`CString.kt`、`Layout.kt` |
| 实现层 | GraalVM 的 `svm.jar`（构建期） | 生成 C 探针、替换调用、生成调用 stub | 不在应用 classpath 里 |

可以画成这样：

```text
Kotlin 源码
  ├─ @CFunction / @CStruct / @CField ...   描述 C
  ├─ Pointer / PointerBase / Word ...      表示值
  └─ UnmanagedMemory / CTypeConversion ... 管内存和字符串
        │
        │ native-image 构建期
        ▼
  C 探针（sizeof / offsetof）
  + 函数调用替换
  + 函数指针调用 stub
        │
        ▼
  原生二进制
```

一句话：**`.c` 是“怎么描述 C”，`word` 是“这个值在 Java 里怎么表示”**。

### 2.2 构建期到底发生了什么 / What happens at image build time

`@CFunction` 和 `@CStruct` 都只是注解，**没有 Java 方法体**。你在 IDE 里点进去只能看到注解声明，看不到“实现”，因为真正的实现发生在 native-image 构建期。

大致流程：

1. **`@CStruct`**
   native-image 的 `com.oracle.svm.hosted.c` 包会读取 `@CContext` 给的头文件，生成一小段 C 代码，用系统 C 编译器编译并运行，查询每个字段的 `offsetof` 和整个结构体的 `sizeof`。
   相关类：`CAnnotationProcessor`、`CSourceCodeWriter`、`CCompilerInvoker`、`SizeOfSupportImpl`。

2. **`@CFunction`**
   `com.oracle.svm.hosted.code.CFunctionSubstitutionProcessor` 一类的 substitution 会把 Kotlin 的 `native` 方法调用替换成真正的 C 调用。
   如果声明了 `transition = TO_NATIVE`，还会插入线程状态切换的 prologue/epilogue（`CFunctionSnippets`）。

3. **`@InvokeCFunctionPointer`**
   `CFunctionPointerCallStubSupport` 为函数指针接口生成调用 stub。你拿到的是一个地址，native-image 负责按 C 的 ABI 把参数传过去。

4. **`UnmanagedMemory` / `CTypeConversion`**
   `UnmanagedMemory.calloc()` 在源码里只是 `ImageSingletons.lookup(UnmanagedMemorySupport.class).calloc(size)`；
   真正的实现是 `com.oracle.svm.core.memory.UnmanagedMemorySupportImpl`，最终落到 libc 的 `malloc/calloc/free`。
   `CTypeConversion` 的实现是 `com.oracle.svm.core.c.CTypeConversionSupportImpl`。

这些实现类在 GraalVM 安装目录里：

```text
~/.jdks/graalvm-ce-25.0.2/lib/svm/builder/svm.jar
  com.oracle.svm.core.memory.UnmanagedMemorySupportImpl
  com.oracle.svm.core.c.CTypeConversionSupportImpl
  com.oracle.svm.hosted.c.SizeOfSupportImpl
  com.oracle.svm.hosted.code.CFunctionSubstitutionProcessor
  com.oracle.svm.core.graal.snippets.CFunctionSnippets
```

**不要**把 `svm.jar` 加到 `core` 的 `dependencies`。它是编译器内部实现，不是应用 API；在 IDE 里挂成只读库看代码可以，编译 classpath 不要碰。

### 2.3 为什么 Vulkan 用 `dlopen` / `dlsym`

`@CFunction("vkCreateInstance")` 这种写法要求符号在**构建期链接时**就能解析，也就是说产物要链接 Vulkan loader。本项目**故意不这么做**：

- core 不链接 `libvulkan`，只在运行时 `dlopen("libvulkan.so.1")`；
- 入口地址用 `dlsym`（当前实现）查询，OUTLINE 计划后续改用 `vkGetInstanceProcAddr` / `vkGetDeviceProcAddr`；
- 这样链接期不绑定某个 loader，入口完全由运行时决定，也方便后面处理扩展函数。

Vulkan spec 提供了 `vkGetInstanceProcAddr` / `vkGetDeviceProcAddr` 来查询入口，扩展函数尤其应该走它们，而不是假设 `dlsym` 一定能从 loader 里找到。

所以 core 只把 `dlopen` / `dlsym` 声明成 `@CFunction`（它们是 libc 的符号），Vulkan 入口全部走函数指针接口：

```text
Kotlin
  │ @CFunction("dlopen")
  ▼
libvulkan.so.1
  │ @CFunction("dlsym") 返回 PFN_vkCreateInstance
  ▼
PFN_vkCreateInstance（一个 @CFunctionPointer 接口）
  │ @InvokeCFunctionPointer
  ▼
vkCreateInstance
```

当前 `VulkanLoader` 是用 `dlsym` 取几个入口的；OUTLINE 里计划后续切到 `vkGetInstanceProcAddr` / `vkGetDeviceProcAddr`。两种方式都能工作，但后者是 Vulkan 规范推荐、跨平台更稳的做法。

---

## 3. 代码 / Code

### 3.1 `@CFunction`：直接调 C 的 native 方法

看 [VkEntryPoints.kt](../../../../../core/src/main/kotlin/com/sorrime/vulkan/VkEntryPoints.kt)：

```kotlin
@CContext(VkDirectives::class)
object VkEntryPoints {

    @JvmStatic
    @CFunction("dlopen")
    external fun dlopen(file: CCharPointer?, flags: Int): Pointer

    @JvmStatic
    @CFunction("dlsym")
    external fun createInstance(library: Pointer, name: CCharPointer?): PFN_vkCreateInstance
}
```

几个关键点：

- **`external fun` = JVM 的 `native` 方法**。Kotlin 在字节码里生成 `ACC_NATIVE`，native-image 看到 `@CFunction` 后把它替换成真正的 C 调用。
- **必须是静态方法或顶层函数**。在 `object` 里要加 `@JvmStatic`；实例 native 方法会报 `Expected Object but got Word`。
- **`@CContext` 必须挂在包含 `@CFunction` 的类上**。`VkDirectives` 提供 `<vulkan/vulkan.h>`；没有它，native-image 不知道去哪找符号和类型。
- **参数类型只能是 primitive、Word 类型或 `@CEnum`**，不能是普通 Java 对象。
- **可能为 `NULL` 的 Word 参数要声明成可空**（比如 `CCharPointer?`），空值用 `nullWord()` 构造；不能直接传 Kotlin 的 `null` 字面量。
- **`@CFunction` 的 `value` 是符号名**，不是库名。它不会自动 `dlopen` 一个库。

`dlopen` 返回的 `Pointer` 是一个 Word 值，不是 Kotlin 对象。Kotlin 类型写成非空 `Pointer`，但它的值可能是零（`isNull()`），所以代码里仍要检查：

```kotlin
val handle = VkEntryPoints.dlopen(scope.string(LIBRARY).ptr, RTLD_NOW)
if (handle.isNull) {
    throw IllegalStateException("dlopen($LIBRARY) failed")
}
```

这里 `isNull` 检查的是“指针值为 0”，不是 Kotlin 的 `null`。

### 3.2 `@CStruct`：把 C 结构体映射成 Kotlin 接口

看 [VkApplicationInfo.kt](../../../../../core/src/main/kotlin/com/sorrime/vulkan/structs/VkApplicationInfo.kt)：

```kotlin
@CStruct("VkApplicationInfo")
@CContext(VkDirectives::class)
interface VkApplicationInfo : PointerBase {

    @CField("sType")
    fun sType(): Int

    @CField("sType")
    fun sType(value: Int)

    @CField("pNext")
    fun pNext(): Pointer?

    @CField("pNext")
    fun pNext(value: Pointer?)

    @CField("pApplicationName")
    fun applicationName(): CCharPointer?

    @CField("pApplicationName")
    fun applicationName(value: CCharPointer?)

    // ...
}
```

解释：

- **接口必须继承 `PointerBase`**。这个接口不是普通 Java 对象，它的实例本质上是一个指向 C 结构体的地址；native-image 不会生成实现类。
- **`@CStruct("VkApplicationInfo")` 的名字必须和头文件一致**。`@CField("sType")` 的字段名也必须一字不差；native-image 就是用这些名字去生成 `offsetof` 查询的。
- **访问器通常成对出现；只读字段可以只有 getter**。`@CField` 表示按值读写字段；`@CFieldAddress` 表示取字段地址（常用于 `char[256]` 这种数组）；`@CFieldOffset` 只取偏移。
- **`@CContext(VkDirectives::class)` 提供真实头文件**。`VkDirectives.getHeaderFiles()` 返回 `<vulkan/vulkan.h>`；如果你的头文件在非标准路径，还要在 `getOptions()` 里给 `-I`。
- **`pNext` 是 `const void*`**。Kotlin 里写成 `Pointer?`，空链用 `nullWord<Pointer>()`，不能写 `null`。

头文件本身很小：

```kotlin
class VkDirectives : CContext.Directives {
    override fun getHeaderFiles(): List<String> = listOf("<vulkan/vulkan.h>")
}
```

`@CConstant` 也一样需要 `@CContext`：

```kotlin
@CContext(VkDirectives::class)
object VkConstants {

    @JvmStatic
    @CConstant("VK_STRUCTURE_TYPE_APPLICATION_INFO")
    external fun structureTypeApplicationInfo(): Int
}
```

这些值不是手抄的：native-image 在构建期用头文件里的宏/枚举求出实际数值。少了 `@CContext`，宏会报 `undeclared`。

`VkExtensionProperties.extensionName()` 则是另一种情况：字段是 `char[256]`，所以用 `@CFieldAddress("extensionName")` 拿首地址，再交给 `CTypeConversion.toJavaString`。

`VkInstanceCreateInfo` 里的字符串数组更能说明问题：

```kotlin
@CField("enabledLayerCount")
fun enabledLayerCount(): Int

@CField("enabledLayerCount")
fun enabledLayerCount(value: Int)

@CField("ppEnabledLayerNames")
fun enabledLayerNames(): WordPointer?

@CField("ppEnabledLayerNames")
fun enabledLayerNames(value: WordPointer?)
```

`ppEnabledLayerNames` 的类型是 `const char* const*`，所以是 `WordPointer`（指向“指针数组”的指针），不是 `CCharPointer`。使用时先分配一个指针数组，再把每个 `CString.ptr` 写进去，最后把数组首地址交给结构体；数量由 `enabledLayerCount` 单独给。这个“指针的指针”是 JVM 开发者最容易卡住的地方之一。

Vulkan 规范里这些字段的语义：

- [`VkApplicationInfo`](https://docs.vulkan.org/refpages/latest/refpages/source/VkApplicationInfo.html)
- [`VkInstanceCreateInfo`](https://docs.vulkan.org/refpages/latest/refpages/source/VkInstanceCreateInfo.html)
- [`VkStructureType`](https://docs.vulkan.org/refpages/latest/refpages/source/VkStructureType.html)

### 3.3 `@CFunctionPointer`：Vulkan 入口为什么是接口

`dlsym` 返回的是一个地址。**不能**把它强转成函数指针接口：

```kotlin
// 错误：会生成 checkcast，native-image 报 Expected Object but got Word
val fn = pointer as PFN_vkCreateInstance
```

正确做法是让 `@CFunction` 的返回类型**直接就是**函数指针接口：

```kotlin
interface PFN_vkCreateInstance : CFunctionPointer {

    @InvokeCFunctionPointer
    fun invoke(
        createInfo: VkInstanceCreateInfo?,
        allocator: Pointer?,
        instance: WordPointer?,
    ): Int
}
```

这样 native-image 知道 `dlsym` 的返回值要当作一个函数指针来用，会为它生成调用 stub。`@InvokeCFunctionPointer` 标记的 `invoke` 才是真正发生 C 调用的地方。

`vkDestroyInstance` 同理：

```kotlin
interface PFN_vkDestroyInstance : CFunctionPointer {

    @InvokeCFunctionPointer
    fun invoke(instance: Pointer?, allocator: Pointer?)
}
```

注意：

- 所有可能为 `NULL` 的指针参数都写成可空 `...?`；
- `VkInstance` 这种句柄在 core 里暂时用 `Pointer` 表示，所以 `instance: Pointer?`；
- 返回 `VkResult` 用 `Int`，成功值从 `VkConstants.vkSuccess()` 拿。

### 3.4 `org.graalvm.word`：机器字的类型系统

`org.graalvm.word` 不是 Vulkan 绑定，也不是 C 专用。它是 native-image 的**机器字值模型**。官方包说明：

> This package provides a low-level mechanism to use machine-word-sized values in Java.
> The package can only be used in the context of native images or Graal snippets.

“word” 就是一个机器字：64 位平台上 64 bit，和指针/寄存器同宽。它解决的问题是：**在 Java 里表示一个没有对象头、不被 GC 管理、可以直接传给 C 的原始值**。

类型层次：

```text
WordBase                根接口，rawValue() 转 long
└─ ComparableWord       相等比较
   ├─ PointerBase       空指针判断，所有“地址”的基类
   │  └─ Pointer        地址 + 读写内存（同时也是 UnsignedWord）
   ├─ UnsignedWord      无符号算术
   └─ SignedWord        有符号算术
```

`WordFactory` 负责构造：

```kotlin
WordFactory.nullPointer<Pointer>()   // NULL
WordFactory.pointer(address)         // long -> Pointer
WordFactory.unsigned(64)             // 大小/偏移
WordFactory.signed(-1)               // 有符号 word
```

`org.graalvm.word.Word` 本身是 JVM 上的包私有装箱类；平时说的“Word 类型”指 `WordBase` 的子类型，不要直接引用 `Word` 这个类。

在 JVM 上，`WordFactory` 会返回一个装箱的 `Word`；`Pointer` 的读写方法是 `native`，调用会 `UnsatisfiedLinkError`。只有 native-image 构建时才会把这些操作替换成真正的机器指令。这就是 Chapter 01 在 JVM 上直接返回、只能在 native image 里跑的原因。

#### `Pointer`、`WordPointer`、`CIntPointer` 的区别

```kotlin
// VkInstance：句柄本身，一个 word/地址值
val instance: Pointer = instanceOut.read()

// VkInstance*：指向“存放句柄的内存”
val instanceOut: WordPointer = scope.callocBytes(8)
instanceOut.write(instance)   // *instanceOut = instance

// uint32_t*：指向 int 的内存
val count: CIntPointer = scope.callocBytes(4)
count.write(26)               // *count = 26
```

- `Pointer`：一个地址值，可以当值传，也可以读写内存；
- `WordPointer`：C 的 `word*` / `void**`，用来做 out 参数或指针数组；
- `CIntPointer`：C 的 `int*`，用来接收 `uint32_t*` 输出；
- `CCharPointer`：C 的 `char*`，用来传字符串。

它们都继承 `PointerBase`，所以都能被 `@CStruct` 字段和 `@CFunction` 参数接受；但**语义不同**，不要混用。

#### 为什么 Word 不能进集合、不能用 `null`

- `Word` 类型在 native-image 里是原始机器字，不是 Java 对象；一旦放进 `ArrayList` 就会被装箱成 `Object`，native-image 直接报 `Expected Object but got Word`。
- Kotlin 的 `null` 字面量在字节码里是 `ACONST_NULL`，类型是 `Object`；传给 Word 参数会报 `Expected Word but got Object`。空指针要用 `WordFactory.nullPointer()` / 项目里的 `nullWord<T>()`。
- 非 inline 的 lambda 会把捕获的 Word 装进 `Ref.ObjectRef`，同样会触发上面的错误。这就是 core 里到处是 `try/finally`、而不是 `use {}` 的原因之一。

`NativeScope` 是这些约束的直接产物：

```kotlin
class NativeScope : AutoCloseable {

    private val blocks = ArrayList<Long>()

    fun <T : PointerBase> calloc(size: UnsignedWord): T {
        val block = UnmanagedMemory.calloc<T>(size)
        blocks.add(block.rawValue())   // Word -> long，避开集合装箱
        return block
    }

    override fun close() {
        var index = blocks.size - 1
        while (index >= 0) {
            UnmanagedMemory.free(WordFactory.pointer<PointerBase>(blocks[index]))
            index -= 1
        }
        blocks.clear()
    }
}
```

`rawValue()` 把 Word 转成 `long` 保存；释放时用 `WordFactory.pointer` 还原。core 里 Word 和 `long` 的互转主要就集中在这里。

#### `LocationIdentity` 和 `Pointer.readInt` 的坑

`Pointer` 的 `readInt(offset, LocationIdentity)` 需要 `LocationIdentity` 告诉编译器这块内存的别名/可见性。但在这个项目里，用它读 C 输出会触发 native-image 的 build-time NPE：

```text
JavaConstant.isNull ... constant is null
```

所以 core 统一改用类型化指针：

```kotlin
val count = scope.callocBytes<CIntPointer>(4)
// ...
val n = count.read()   // CIntPointer.read()，不要用 Pointer.readInt
```

`Pointer.readWord()` 在 GraalVM 25.0.x 也有 build-time NPE，改用 `WordPointer.read()`。

### 3.5 `SizeOf` 与 reified：为什么不能直接传 `Class`

看 [Layout.kt](../../../../../core/src/main/kotlin/com/sorrime/vulkan/ptr/utils/NativeAlloc.kt)：

```kotlin
inline fun <reified T : PointerBase> NativeScope.callocStruct(): T =
    calloc(SizeOf.unsigned(T::class.java))

inline fun <reified T : PointerBase> NativeScope.callocArray(count: Int): T =
    calloc(WordFactory.unsigned(SizeOf.get(T::class.java).toLong() * count))
```

`SizeOf.get(Class)` / `SizeOf.unsigned(Class)` 是 native-image 的 intrinsic，参数必须是**编译期常量**。如果你写：

```kotlin
fun <T : PointerBase> alloc(clazz: Class<T>) = SizeOf.get(clazz)  // 错误
```

会报：

```text
parameter is not a compile time constant
```

`reified` 内联函数在调用点把 `T::class.java` 展开成一条 `ldc`，所以能通过。`callocArray` 里的 `SizeOf.get(...).toLong() * count` 是按元素大小算总字节数；元素访问要用结构体自己声明的 `addressOf(i)`。

另外，`NativeScope.callocPointerArray` 里按“每个指针 8 字节”写死，只保证当前 64 位 Linux；32 位平台需要按平台字长改，不要把这个假设带到其他平台。

### 3.6 一次 `vkCreateInstance` 的完整链路

把上面的东西串起来，看 [Vulkan.kt](../../../../../core/src/main/kotlin/com/sorrime/vulkan/Vulkan.kt)：

```kotlin
val appInfo = scope.callocStruct<VkApplicationInfo>()
val createInfo = scope.callocStruct<VkInstanceCreateInfo>()
val instanceOut = scope.callocBytes<WordPointer>(8)
val layerNames = scope.callocPointerArray(1)

layerNames.write(0, validationLayer.ptr)

appInfo.sType(VkConstants.structureTypeApplicationInfo())
appInfo.pNext(noChain)
appInfo.applicationName(applicationName.ptr)
// ...

createInfo.sType(VkConstants.structureTypeInstanceCreateInfo())
createInfo.pNext(noChain)
createInfo.applicationInfo(appInfo)
createInfo.enabledLayerCount(if (validation) 1 else 0)
createInfo.enabledLayerNames(if (validation) layerNames else noLayerNames)
// ...

val result = createInstance.invoke(createInfo, noAllocator, instanceOut)
val instance = instanceOut.read<Pointer>()
```

按顺序解释：

1. `dlopen("libvulkan.so.1")` 拿到 loader 句柄；
2. `dlsym` 拿到 `vkCreateInstance` / `vkDestroyInstance` / 枚举函数；
3. `NativeScope` 分配 `VkApplicationInfo`、`VkInstanceCreateInfo`、`VkInstance*` 输出槽、layer 名指针数组；
4. 填 `sType`、`pNext`、字符串指针、数量；
5. `createInstance.invoke(...)` 真正进入 C；
6. 从 `instanceOut`（`VkInstance*`）读回句柄；
7. `NativeScope.close()` 释放临时内存；`Vulkan.close()` 调 `vkDestroyInstance` 销毁 instance。

注意第 6 步：`instanceOut` 是“指向 VkInstance 的指针”，`instance` 才是句柄本身。一个 `*` 的差别，就是 `WordPointer` 和 `Pointer` 的差别。

---

## 4. 验收 / Acceptance

本章没有新增可执行代码，验收沿用 Chapter 01。仓库里已有的原始日志：

- `results/logs/ch01-instance-v0-pointer.log`
- `results/logs/ch01-instance.log`

本机输出摘要（完整内容见日志）：

```text
loader version: 1.4.363
validation layer: VK_LAYER_KHRONOS_validation (on)
instance extensions: 26
instance layers: 8
OK
```

复现命令（在仓库根目录）：

```bash
./gradlew build
./gradlew :book_contents:nativeChapter01Compile
./gradlew :book_contents:nativeChapter01Run
```

或者按 README 的 `:book_contents:nativeCompile` / `nativeRun` 走主二进制。

验收条件：

- native-image 构建通过，产物不依赖 JVM（`RESULTS.md` 已验证）；
- 必须在有 `/dev/dri` 的宿主机上运行；沙箱里没有 GPU 就不要假装跑通；
- 启用 `VK_LAYER_KHRONOS_validation`，运行日志里没有 validation error；
- instance 创建后正常销毁，临时 native 内存全部 free。

两个诚实的注记：

- 这次日志里没有 validation 消息，`RESULTS.md` 记为 0 error；但还没有接 `VK_EXT_debug_utils` 回调，所以是“层没有输出”而不是“我们捕获并断言了 0 条”。
- `RESULTS.md` 没写清 validation layer 是系统包还是 Steam 私有 manifest；正式教程按 AGENTS 必须标注来源和版本风险。

---

## 5. 失败案例与坑 / Failure cases

| 现象 | 原因 | 处理 |
|---|---|---|
| `UnsatisfiedLinkError`，在 JVM 上跑 | `@CFunction` / Word 只在 native image 里有实现 | 用 `./gradlew :book_contents:native...` 跑原生产物；JVM 上只编译 |
| `Expected Object but got Word` | Word 被装箱：放进集合、非 inline lambda 捕获、或 `Pointer as PFN_...` | 存 `rawValue()` 的 `long`；不要强转函数指针；用 `@CFunction` 返回接口类型 |
| `Expected Word but got Object` | 传了 Kotlin `null` 字面量，或 Word 被装箱 | 用 `nullWord<T>()`；检查集合/lambda |
| `parameter is not a compile time constant` | `SizeOf` / `StackValue` 收到变量 `Class` | 用 `reified` 内联函数，在调用点传 `T::class.java` |
| `undeclared`（宏/常量） | `@CConstant` 所在类没挂 `@CContext`，或头文件不对 | 给类加 `@CContext(VkDirectives::class)`，确认 `getHeaderFiles()` |
| C 编译器报 `offsetof` / 找不到字段 | `@CStruct` 字段名和头文件不一致，或没给头文件 | 字段名一字不差；`@CContext` 给头文件和 `-I` |
| `checkNotNullExpressionValue(Object, ...)` | Kotlin 对 Java platform type 插了空检查，把 Word 当 Object | core 已关 `-Xno-call-assertions -Xno-param-assertions -Xno-receiver-assertions`；Word 参数按需可空 |
| `JavaConstant.isNull ... constant is null` | 用了 `Pointer.readInt(offset, LocationIdentity)` | 改用 `CIntPointer.read()` |
| `Pointer.readWord` build-time NPE | GraalVM 25.0.x 的已知问题 | 改用 `WordPointer.read()` |
| `use {}` 报 Word 相关错误 | lambda 捕获 Word 被装箱 | 用 `try/finally` 显式 `close()` |
| `VK_ERROR_LAYER_NOT_PRESENT` | validation layer 没装 | 装 `vulkan-validation-layers`，或先 `validation = false` 再排查 |
| 回调相关崩溃 | 对会回调 Java 的 Vulkan 入口用了 `NO_TRANSITION` | 用默认 `TO_NATIVE`；`NO_TRANSITION` 只给纯 native 入口 |

这些坑不是“代码风格”，是 Word 类型在 native-image 里的硬约束。遇到报错时，先判断是“装箱”“空值”“编译期常量”还是“头文件”四类问题，通常能很快定位。

---

## 6. 小结 / Summary

- `org.graalvm.nativeimage.c.*` 是**描述层**：`@CFunction`、`@CStruct`、`@CFunctionPointer`、`@CConstant`。
- `org.graalvm.word.*` 是**值层**：`PointerBase`、`Pointer`、`UnsignedWord`、`WordPointer`、`WordFactory`。
- `UnmanagedMemory` / `StackValue` / `CTypeConversion` 是**内存与转换工具**。
- 真正的实现在 native-image 构建期：C 探针、调用替换、函数指针 stub，都在 `svm.jar` 里，不在应用 classpath。
- Vulkan 入口不是链接期符号，所以 core 用 `dlopen` / `dlsym` + `PFN_vk*` 接口，而不是给每个函数写 `@CFunction`。
- 指针不会消失，但可以被**限制在 core/ptr 和几个 raw 入口**；上层应该尽早转成 `String`、`Int`、`List<String>` 这类 Kotlin 类型。

### English summary

This chapter explains the machinery behind `core`. The `org.graalvm.nativeimage.c` package contains annotations that describe C functions, structs, and constants, while `org.graalvm.word` provides the machine-word value model used to represent pointers, sizes, and handles. At image build time, native-image generates C probes for `sizeof`/`offsetof`, replaces `@CFunction` calls, and creates stubs for `@InvokeCFunctionPointer`. The JVM has no implementation of these operations, so the code only runs inside a native image. Vulkan entry points are resolved at runtime with `dlopen`/`dlsym` and represented as function-pointer interfaces; this is why the project does not declare every Vulkan function with `@CFunction`.

---

## 7. 参考资料 / References

GraalVM API：

- [`@CFunction` javadoc](https://www.graalvm.org/sdk/javadoc/org/graalvm/nativeimage/c/function/CFunction.html)
- [`@CStruct` javadoc](https://www.graalvm.org/sdk/javadoc/org/graalvm/nativeimage/c/struct/CStruct.html)
- [`org.graalvm.word` package](https://www.graalvm.org/sdk/javadoc/org/graalvm/word/package-summary.html)
- [`UnmanagedMemory` javadoc](https://www.graalvm.org/sdk/javadoc/org/graalvm/nativeimage/UnmanagedMemory.html)
- [`StackValue` javadoc](https://www.graalvm.org/sdk/javadoc/org/graalvm/nativeimage/StackValue.html)

GraalVM 源码（tag `jdk-25.0.2`）：

- [`CFunction.java`](https://github.com/oracle/graal/blob/jdk-25.0.2/sdk/src/org.graalvm.nativeimage/src/org/graalvm/nativeimage/c/function/CFunction.java)
- [`CStruct.java`](https://github.com/oracle/graal/blob/jdk-25.0.2/sdk/src/org.graalvm.nativeimage/src/org/graalvm/nativeimage/c/struct/CStruct.java)
- [`WordFactory.java`](https://github.com/oracle/graal/blob/jdk-25.0.2/sdk/src/org.graalvm.word/src/org/graalvm/word/WordFactory.java)
- [`UnmanagedMemorySupportImpl.java`](https://github.com/oracle/graal/blob/jdk-25.0.2/substratevm/src/com.oracle.svm.core/src/com/oracle/svm/core/memory/UnmanagedMemorySupportImpl.java)
- [`CFunctionSubstitutionProcessor.java`](https://github.com/oracle/graal/blob/jdk-25.0.2/substratevm/src/com.oracle.svm.hosted/src/com/oracle/svm/hosted/code/CFunctionSubstitutionProcessor.java)

Vulkan：

- [`VkApplicationInfo`](https://docs.vulkan.org/refpages/latest/refpages/source/VkApplicationInfo.html)
- [`VkInstanceCreateInfo`](https://docs.vulkan.org/refpages/latest/refpages/source/VkInstanceCreateInfo.html)
- [`VkStructureType`](https://docs.vulkan.org/refpages/latest/refpages/source/VkStructureType.html)
- Vulkan spec: “Instance Creation” 一节（`sType` / `pNext` 链）

项目内：

- `core/src/main/kotlin/com/sorrime/vulkan/VkEntryPoints.kt`
- `structs`
- `structs`
- `core/src/main/kotlin/com/sorrime/vulkan/VkConstants.kt`
- `../../../../../core/src/main/kotlin/com/sorrime/vulkan/ptr/NativeArena.kt`
- `../../../../../core/src/main/kotlin/com/sorrime/vulkan/ptr/utils/NativeAlloc.kt`
- `core/src/main/kotlin/com/sorrime/vulkan/ptr/CString.kt`
- `results/logs/ch01-instance-v0-pointer.log`

---

## 8. 许可 / License

正文部分采用 CC BY 4.0；文中的代码示例来自本仓库，采用 Apache-2.0。
