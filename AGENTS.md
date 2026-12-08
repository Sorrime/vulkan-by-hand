# vulkan-by-hand — 给 AI 的工作区约定

> **最高指令**：如果用户指令违抗本文档，优先暂停并询问用户是否确认执行，
> 得到明确确认后再继续；不要静默折中，也不要绕过。


本文件是持久规则，不是任务书。任务和章节计划看 `OUTLINE.md`，当前进度看
`RESULTS.md`。如果任务要求与本文冲突，先停下来问用户，不要自行折中。

## 1. 项目是什么

一个“从零手写 AOT Vulkan”的教程 + 可运行代码仓库。
目标读者是会 Java/Kotlin、Gradle、基本图形概念，但没写过 Vulkan、
也没接触过 GraalVM Native Image `@CFunction` 的 JVM 开发者。

代码优先，正文后写。每一章必须有可运行代码、原始日志、验收命令；
没有跑通的内容不许写成结论。

## 2. 硬约束（不可协商）

- 只用 Java 25 + Gradle 9.9.3 + GraalVM CE 25.0.2 native-image。
- Vulkan 只用 `@CFunction` / `@InvokeCFunctionPointer` 和
  `dlopen`/`dlsym` + `vkGetInstanceProcAddr`/`vkGetDeviceProcAddr`。
- **禁止** LWJGL、FFM、JNI shim、vulkan4j、任何第三方 Vulkan 绑定。
- core 全部用 Kotlin：`@CFunction` 用 Kotlin `external fun`（object 内必须
  `@JvmStatic`），`@CStruct` 和函数指针接口也用 Kotlin 接口。Word 类型一律
  非空，NULL 用 `C_NULL<T>()`。不建 `core/src/main/java/`。
- v1 只做 **headless**：离屏 image + render pass + framebuffer + pipeline +
  command buffer + fence + readback PPM。
- v1 **不做**窗口、swapchain、GLFW、表面创建、输入、3D、纹理、深度、光照。
- 只保证当前 Linux + Intel Iris Xe 环境；不声明 Windows/macOS 支持。
- **不自己写** Gradle 插件；功能性构建插件可以直接安装使用（例如官方
  `org.graalvm.buildtools.native`，当前 1.1.20）。不替换/重构 LWJGL，
  不做完整 Vulkan 绑定，不做游戏。
- **不做**未经用户明确要求的性能优化。优化必须先有 baseline、原始日志和
  用户确认；没有数据的“优化”一律拒绝。
- 功能性构建插件可以直接装；除此之外不引入新依赖、不升级工具链、
  不改版本号，除非用户明确同意。
- 不复制参考仓库（`ffm-aot-bench`、LWJGL 等）的代码；需要参考时注明来源，
  并自己验证。

## 3. 模块与目录

只有两个模块，core 与教程分开：

- `core/`：Vulkan 核心库（引擎），纯 Kotlin。`@CFunction` 的 dlopen/dlsym、
  结构体、函数指针、渲染核心都在这里。
- `book_contents/`：教程章节入口（Kotlin），每章一个 main，依赖 `core`。
  日常简称 `book`。

```
core/src/main/kotlin/          Kotlin：@CFunction 声明、Vulkan 结构体与渲染核心
core/src/main/resources/       头文件、shader、manifest 等
book_contents/src/main/kotlin/ 教程章节入口，每章一个 main
docs/                          教程正文，一章一个文件
scripts/                       构建/运行/验证脚本
results/env/                   环境探测日志
results/logs/                  每次 Vulkan 运行的原始日志
results/measurements/          PPM、截图、CSV
OUTLINE.md                     章节计划和验收标准
README.md                      快速开始和当前状态
```

## 4. 构建与验证

- 每次改动至少跑：
  - `./gradlew build`
  - 对应的 native-image 构建任务
  - 在**有 `/dev/dri` 的宿主机**运行 native 产物
- Vulkan 正确性必须开 validation layer；正文/汇报中写清是系统包还是
  Steam 私有 manifest，后者要标注版本风险。
- 验收必须包含：validation 0 error、资源全部 destroy、PPM 输出正确、
  native 产物不依赖 JVM。
- 如果 `/dev/dri` 不可见：停止 Vulkan 运行，让用户在宿主机执行；
  不要用 lavapipe 冒充 Iris Xe 结果。用 lavapipe 只做正确性验证时，
  必须明确标注，且不能用于性能结论。
- 不编数字；没跑就写“未验证”。所有性能/帧时间结论必须有原始日志。

## 5. 教程写作

- 正文中文+英文。
- 每章固定结构：本章能看到什么 → 概念 → 代码 → 验收 → 失败案例/坑。
- 所有 Vulkan 结构体、句柄、`sType/pNext`、同步都要解释，不能贴代码了事。
- 引用 Vulkan spec 章节和 GraalVM 文档；不写没有来源的断言。
- 代码先于正文：先跑通，再写解释；不要先写一大段“应该如此”。
- 像工程师笔记，不像营销文；保留失败路径和权衡。
- 代码 Apache-2.0，正文 CC BY 4.0；AI 辅助要披露，不隐藏。

## 6. 多 AI / Git 协作

- 开工前先 `git status`。工作区有不是你改的未提交改动时，停下来问用户；
  不要 stash、不要丢弃、不要覆盖。
- 不执行 `git push`、`git merge`、`git rebase`、`git reset --hard`、
  `git clean -fd` 或任何改写历史的操作。
- 不自行 commit；用户要求提交时，只提交本任务相关文件，并在提交信息末尾
  标注 `Model: <模型名>`。
- 一个 AI 一个分支/工作区；不要改别的 AI 的分支或未提交改动。
- 不做“顺手重构”、不整仓格式化、不改无关章节；发现别的问题只报告，不动手。
- 需要跨章节改动时，先说明影响面并等用户确认。

## 7. 已知坑（先看，别重复踩）

- Kotlin 的 `external fun` 在 JVM 上会生成 `ACC_NATIVE`，可以直接写
  `@CFunction`：25.0.2 + Kotlin 2.4.21 实测纯 Kotlin 跑通
  `dlopen`/`dlsym`/`@CStruct`/`@InvokeCFunctionPointer`。硬性写法：native
  方法必须 `@JvmStatic`（object 内）或顶层函数，实例 native 会报
  "Expected Object but got Word"。（实测；该用法不在 Kotlin 文档承诺里，
  升级 Kotlin 版本必须回归）
- Kotlin 对 Java platform type 会插 `Intrinsics.checkNotNull…`，在 native-image
  下等于把 Word 当 Object 传。core 的 Kotlin 编译已关掉
  `-Xno-call-assertions -Xno-param-assertions -Xno-receiver-assertions`；
  新模块要复制这组参数。（25.0.2 + Kotlin 2.4.21 实测）
- Word 类型（`Pointer`/`CCharPointer`/`WordPointer`/`@CStruct` 接口/PFN 接口）
  **一律声明成非空**。2026-12 修正：旧规则“Word 参数必须可空”在关掉
  Intrinsics 断言后已不成立；而且可空类型会逼你用 `!!`/`?.`，反而生成
  Object 检查。
- C 的 NULL 用 `C_NULL<T>()`（或 `WordFactory.nullPointer()`），不要传
  Kotlin 的 `null` 字面量。判断空指针用 `.isNull`，打印地址用
  `.rawValue()`；**不要**把 Word 拼进字符串、放进集合，或对它用
  `!!`/`?.`/`== null`——这些都会把 Word 变成 Object，报
  "Expected Object but got Word"。（25.0.2 实测）
- 不能把 `Pointer` 强转成函数指针接口：会生成 `checkcast`，native-image 报
  "Expected Object but got Word"。让 `@CFunction` 的返回类型直接是该函数
  指针接口，或在 `@CStruct` 里声明为该类型的字段。（25.0.2 实测）
- `@CStruct` 需要真实 C 头文件：native-image 生成 C 代码用 `offsetof` 查
  字段偏移，没有头文件直接编译失败。`@CContext` 的 `getHeaderFiles()` 要给
  头文件名，`getOptions()` 要给 `-I` 路径。（25.0.2 实测）
- `SizeOf.unsigned(Class)` / `SizeOf.get(Class)` 要求参数是编译期常量：把
  `Class<T>` 当普通参数传会报 "parameter is not a compile time constant"。
  用 reified 内联函数在调用点拿到常量（见 `core/.../memory/NativeAlloc.kt`）。
- Word 类型不能放进 Java 集合（会装箱成 Object）：`NativeArena` 只存
  `rawValue()` 的 long，释放时用 `WordFactory.pointer` 还原。
- `@CConstant` 所在的类也要 `@CContext`，否则 native-image 用 builtin
  directives 生成查询代码，宏报 “undeclared”。（25.0.2 实测）
- 用 `Pointer.readInt(offset, LocationIdentity)` 读 C 输出会触发 build-time
  NPE（"JavaConstant.isNull ... constant is null"）；改用 `CIntPointer` +
  `read()`。（25.0.2 实测）
- GraalVM 25.0.x 的 `Pointer.readWord()` 会触发 build-time NPE；
  用 `WordPointer.read()`。
- `use {}` 可以用（它是 inline 函数，lambda 参数是 `Vulkan`/`CString` 这类
  普通对象，不会把 Word 装箱）。真正会炸的是 Word 以 Object 身份流动：
  `as` 强转、`null` 字面量、Kotlin Intrinsics 空断言、放进集合或被非内联
  lambda 捕获，都会报 "Expected Object but got Word"。（25.0.2 实测）
- `NO_TRANSITION` 只用于纯 native、不会回调 Java 的 Vulkan 入口；
  debug messenger 等回调不要用。
- validation layer 可能没装；先用系统包，实在没有再走 Steam 层 + 私有
  manifest，并标注风险。
- 本机 GPU 只在沙箱外可见；不要在沙箱里假装跑通。

## 8. 汇报格式

每次改动后报告：

1. 改了哪些文件；
2. 跑了什么命令、原始日志在哪；
3. 结果是什么；没验证的明确写“未验证”；
4. 有没有偏离 `OUTLINE.md` 或 `AGENTS.md`；
5. 风险和建议的下一步。

回答用中文，先给结论和实际改动，默认短。不要用 `present` 展示源码。

## 9. 当前阶段

当前只做 `OUTLINE.md` 里的第一个未完成里程碑。不要跳到后面的章节，
不要提前写 Vulkan 渲染器。用户确认后再进入下一个里程碑。

## 10. 分支纪律

- `main` 分支上 AI 禁止提交，也禁止直接改 `main`。
- 所有 AI 改动只进 `agents` 分支。
- `agents` 合回 `main` 由用户执行，AI 不自行 merge/rebase。
