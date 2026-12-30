# AI 使用声明 / AI Usage Disclosure

本仓库是“从零手写 AOT Vulkan”的教程与可运行代码项目。为了让读者知道哪些部分有 AI 参与、哪些结论需要以实际代码和日志为准，特此披露 AI 使用情况。

本文件是声明，不是免责声明，也不改变代码与正文的许可证。

## 使用的 AI 工具

- 主要编码/写作助手：DeepSeek Harness
- 模型：`deepseek-flash`
- 使用时间：2026-12-04 起，持续到本文件最后更新
- 使用方式：对话式协作——AI 起草代码、注释、测试和教程草稿，作者给出方向、约束、评审意见并在宿主机上运行验证

如果还使用了其他 AI 工具或模型（过去或以后），应由作者在本节追加记录；本文件不声称覆盖未记录的工具。

## AI 参与的范围

| 部分 | AI 参与方式 | 作者责任 |
|---|---|---|
| `core/` Kotlin 代码 | 起草指针层、native 内存封装、`@CStruct`/`@CFunctionPointer` 声明、重构与注释 | 决定架构与硬约束、review、修正、编译和运行验证 |
| `core/` 注释/KDoc | 起草说明，包括 `NativeArena`、`CString`、Word 类型限制、C 接口与内存模型背景 | 核对所有权/生命周期/ABI 说法，发现并修正过错误注释 |
| Chapter 00 / 01 代码 | 起草示例与调试过程 | 在宿主机运行 native-image、接 validation、归档日志 |
| 教程草稿 | 起草 `book_contents/src/main/books/agents/` 下的临时讲义 | 最终教程由作者重写；AI 草稿不是最终正文 |
| 测试 | 起草 `NativeMemoryTest` 等 native 测试 | 运行测试、判断断言是否真的验证了契约 |
| 构建/环境 | 建议命令和排查思路 | 实际执行构建与运行；没有跑过的内容不得写成结论 |
| 教程语言优化      | 优化 `book_contents/src/main/books`下的正式讲义的语言，使得语言更精炼更准确          | 所有内容均没有AI直接修改（除格式化），均是作者逐字逐句编写                        |

## 作者保留的判断

以下内容由作者决定，不是 AI 自行决定：

- 项目目标与 v1 范围（headless、不做窗口/swapchain/GLFW）；
- 硬约束：Java 25 + Gradle 9.9.3 + GraalVM CE 25.0.2；只用 `@CFunction`/`@InvokeCFunctionPointer` + `dlopen`/`dlsym`；不用 LWJGL、FFM、JNI shim、vulkan4j；
- core 的定位、命名、模块拆分和是否引入新抽象；
- 每一章的验收标准、是否接受某个设计权衡；
- 是否提交、提交范围，以及最终发布内容。

AI 的职责是起草和提供建议，不是替作者做最终决定。

## 验证与限制

- AI 不能代替实机验证。Vulkan 调用、validation layer、GPU 行为和最终日志必须由作者在带 `/dev/dri` 的宿主机上执行；AI 只根据作者提供的输出或仓库日志整理结论；
- AI 生成的内容可能出错。本项目已经出现过“旧规则说 Word 参数可空”“`pNext` 写 Kotlin `null`”“`getMacroDefinitions` 带值宏生成非法 C”等错误，都是通过编译、native-image 构建或实际运行发现并修正的；
- 没有原始日志的数字、帧时间、validation 结论，都不能当作已验证结果；
- 本文件不保证 AI 生成部分没有错误，也不保证其适合任何特定用途。

## 许可证与第三方内容

- 代码：Apache License 2.0；
- 教程正文：CC BY 4.0；
- AI 辅助产生的代码和文字，在作者有权许可的范围内按上述许可证发布；
- 项目不复制 LWJGL、`ffm-aot-bench` 等参考仓库的代码；需要参考时在正文/注释中注明来源，并自行验证；
- 如果以后引入生成的 Vulkan 声明（例如从 `vk.xml` 生成），应注明生成器、输入版本和生成范围，并遵守相应上游许可证。

AI 输出不改变第三方许可证、商标或专利的适用规则。

## 如何更新

使用新的 AI 工具、模型或明显改变 AI 参与范围时，在本文件追加一条记录，至少包含：

- 日期；
- 工具/模型；
- 参与的文件或章节；
- 由谁运行验证、日志在哪里。

不要在事后删除历史披露；可以补充更正。

## English summary

This repository uses AI assistants as drafting and review aids. The main assistant used so far is DeepSeek Harness (model `deepseek-flash`), starting in December 2026. AI drafted Kotlin code, comments, tests, and provisional chapter notes; the author set the project constraints, reviewed and corrected the output, built the native images, and ran Vulkan validation on the host.

AI-generated content is not treated as verified fact. Only commands and logs actually run by the author count as evidence. Code is licensed under Apache-2.0 and prose under CC BY 4.0. AI assistance does not change the licensing of third-party material, and AI tools or models added later should be recorded in this file.
