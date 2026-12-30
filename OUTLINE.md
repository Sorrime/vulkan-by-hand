# OUTLINE — vulkan-by-hand

章节计划与验收标准。当前进度见 `RESULTS.md`。

> **2026-12-17 范围调整**：作者确认不再以 headless / 离屏 PPM 为目标。
> 本阶段按 [vulkan-tutorial.com](https://vulkan-tutorial.com/) 的 **Drawing a triangle**
> 路线做窗口版第一个三角形，窗口使用 GLFW。
>
> 当前 `Introduction.md` 仍写着“最终产物是 PPM”，`AGENTS.md` §4 的验收条款也仍包含
> “PPM 输出正确”；这两处需要在后续提交中同步改成窗口/三角形验收。
> 本文件先按作者的最新决定记录章节计划。

## 目标（v1）

按 vulkan-tutorial.com 的顺序，用 Kotlin + GraalVM native-image 手写：

**instance → physical device → logical device/queue → window surface → swap chain →
image views → render pass → shader modules → graphics pipeline → framebuffers →
command buffers → frames in flight → swap chain recreation → 窗口显示第一个三角形**

范围**截止到 `Drawing a triangle / Swap chain recreation`**。

- 窗口：GLFW（与网站一致），通过自己的 `@CFunction`/`dlopen`/`dlsym` 绑定调用，不引入 LWJGL 等第三方 Vulkan 绑定；
- 绘制：第一个三角形使用硬编码顶点，不需要 vertex buffer、uniform、纹理、深度或模型加载；
- 最终验收：窗口中出现三角形，resize/minimize 不崩，validation layer 0 error，资源全部 destroy。

### 本阶段不包含（网站后续章节）

- Vertex buffers
- Uniform buffers
- Texture mapping
- Depth buffering
- Loading models
- Generating mipmaps
- Multisampling
- Compute shader

这些章节在第一个三角形完成后再进入 OUTLINE。

## 环境与前提

- Java 25、Gradle 9.9.3、GraalVM CE 25.0.2 native-image；
- Vulkan loader、`vulkan/vulkan.h`、`VK_LAYER_KHRONOS_validation`、`glslc`；
- GLFW（带 Vulkan surface 支持；Linux 上需要窗口系统，X11/Wayland 均可，实际验证以本机为准）；
- 只保证当前 Linux + Intel Iris Xe 环境；不声明 Windows/macOS 支持；
- 不引入 GLM：第一个三角形不需要线性代数库；
- 本项目当前只有 `@CFunction`/`@InvokeCFunctionPointer` + `dlopen`/`dlsym`；GLFW 的 C 函数也走这套方式。

## 每章验收基线

- 对应 native-image 构建任务通过；产物在 `book_contents/build/native/nativeCompile/<ImageName>`；
- 在 `/dev/dri` 和窗口系统可用的宿主机上运行，原始 stdout/stderr 归档到 `results/logs/`；
- 打开 validation layer 时 0 error；写清 validation layer 的来源/版本；
- 本章创建的资源全部 destroy；窗口正常关闭；
- native 产物不依赖 JVM；
- 正文放在 `book_contents/src/main/books/`（作者从 2026-12 起的目录约定），代码先跑通。

网站里的 **Introduction**、**Overview**、**Graphics pipeline basics / Introduction**、
**Fixed functions** 是概念或增量页，不各自造一个独立 main；它们的验收并入相邻可运行章节。

## 章节

章节顺序、目录分类和标题与 vulkan-tutorial.com 对齐；本地文件按同名标题放在 `book_contents/src/main/books/` 下。

| 网站章节 | 内容 | 验收 |
|---|---|---|
| Introduction | 教程动机、目标读者、AI 使用披露、平台限制 | 概念页；与 `AI_USAGE.md` 链接，无独立运行产物 |
| Overview | Vulkan 总览：instance/device/queue/swapchain/pipeline 各角色 | 概念页；无独立运行产物 |
| Development environment | GraalVM/Gradle/Vulkan/validation/GLFW/glslc 环境；最小窗口 + 扩展数 smoke test | native 产物打开窗口，打印 extension count 后正常关闭 |
| Drawing a triangle / Setup / Base code | 应用骨架、GLFW 初始化、窗口、主循环、cleanup | 窗口能打开并关闭；无泄漏、无崩溃 |
| Drawing a triangle / Setup / Instance | `VkApplicationInfo`、`VkInstanceCreateInfo`、`sType`/`pNext`、`vkCreateInstance`/`vkDestroyInstance`、扩展枚举 | `vkCreateInstance result = 0`，枚举 26 个扩展，instance 正常销毁 |
| Drawing a triangle / Setup / Validation layers | 启用 `VK_LAYER_KHRONOS_validation`，接 `VK_EXT_debug_utils` messenger | validation layer on；故意制造一次错误能看到 VUID；正常路径 0 error |
| Drawing a triangle / Setup / Physical devices and queue families | `vkEnumeratePhysicalDevices`、`VkPhysicalDeviceProperties`、queue family 标志 | 选出 Intel Iris Xe，打印 API 版本、队列族与 flags |
| Drawing a triangle / Setup / Logical device and queues | `VkDeviceQueueCreateInfo`、`vkCreateDevice`、`vkGetDeviceProcAddr`、取 queue | device + queue 创建成功；销毁后 validation 0 error |
| Drawing a triangle / Presentation / Window surface | `VK_KHR_surface` + 平台扩展；GLFW 创建 `VkSurfaceKHR` | surface 创建/销毁；validation 0 error |
| Drawing a triangle / Presentation / Swap chain | surface capabilities、格式、present mode、extent；swapchain 与 images | swapchain 创建成功，打印所选格式/mode/extent；销毁干净 |
| Drawing a triangle / Presentation / Image views | 为每个 swapchain image 创建 `VkImageView` | image view 数量等于 swapchain image 数；销毁干净 |
| Drawing a triangle / Graphics pipeline basics / Introduction | graphics pipeline 各阶段概览；`createGraphicsPipeline` 骨架 | 概念/骨架页，并入后续 pipeline 验收 |
| Drawing a triangle / Graphics pipeline basics / Shader modules | GLSL vertex/fragment shader；`glslc` 生成 SPIR-V；创建 shader module | SPIR-V 生成，shader module 创建/销毁 |
| Drawing a triangle / Graphics pipeline basics / Fixed functions | vertex input、input assembly、viewport/scissor、rasterizer、multisampling、color blend、pipeline layout | 所需结构体与 pipeline layout 配置完成，后续能创建 pipeline |
| Drawing a triangle / Graphics pipeline basics / Render passes | attachment、subpass、dependency；render pass 创建 | render pass 创建/销毁；validation 0 error |
| Drawing a triangle / Graphics pipeline basics / Conclusion | 组合 pipeline state；`vkCreateGraphicsPipelines` | pipeline 创建成功；销毁后 validation 0 error |
| Drawing a triangle / Drawing / Framebuffers | 为每个 swapchain image 创建 framebuffer | framebuffer 创建/销毁；数量与 image views 一致 |
| Drawing a triangle / Drawing / Command buffers | command pool、command buffer、begin/record/end | command buffer 成功录制；资源销毁干净 |
| Drawing a triangle / Drawing / Rendering and presentation | acquire/submit/present，semaphores/fences，draw frame，窗口事件循环 | 窗口显示三角形；关闭窗口正常退出；validation 0 error |
| Drawing a triangle / Drawing / Frames in flight | 多帧并行，fence 等待，每帧资源独立 | 连续多帧显示；窗口关闭后 validation 0 error，无泄漏 |
| Drawing a triangle / Swap chain recreation | resize/minimize 处理；重建 swapchain、image views、framebuffers | 窗口 resize 后三角形仍正确显示；minimize 不崩；validation 0 error |

## 当前状态

- **文档/分类**：`book_contents/src/main/books/` 已开始按网站目录建立：
  - `Introduction.md`（已有草稿，但仍写着离屏 PPM，需按新方向改写）；
  - `Overview.md`（已有）；
  - `Drawing a triangle/Setup/Base Code.md`、`Instance.md`（已建立）。
- **可复用代码**：core 的 `NativeArena` / `NativeString` / `NativePointer*` / `NativeSize` / `C_NULL<T>()`、
  `VkEntryPoints`、`VkConstants` 已可用；它们不绑定 headless 或窗口模式。
- **已有代码**：`Chapter01.kt` 仍是旧的 headless instance 流程（创建 instance、枚举扩展、启用 validation），
  还没有 GLFW 窗口和 surface；进入 `Base code` 后应改成窗口版骨架，不能直接当作网站 `Setup / Instance` 的最终实现。
- **未开始**：Validation layers 的 debug messenger、physical device、logical device、surface、swapchain、
  image views、graphics pipeline、framebuffers、command buffers、frames in flight、swap chain recreation。
- **下一步**：按网站顺序先写 `Setup / Base code` 的窗口骨架，再把现有的 instance 代码迁移到 `Setup / Instance`。
