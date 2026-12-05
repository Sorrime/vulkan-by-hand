# OUTLINE — vulkan-by-hand

章节计划与验收标准。当前进度见 `RESULTS.md`。

## 目标（v1）

headless 离屏渲染：

**instance → physical device → device → image → render pass → framebuffer →
pipeline → command buffer → fence → readback PPM**

不做窗口、swapchain、GLFW、表面创建、输入、3D、纹理、深度、光照。

## 每章的验收基线

- `./gradlew :book_contents:nativeCompile` 通过，产物在
  `book_contents/build/native/nativeCompile/vulkan-by-hand`
- 在 `/dev/dri` 可见的宿主机上跑原生产物，原始输出归档到 `results/logs/`
- 打开 validation layer 时 0 error；层没装就明确写“未验证”
- 本章创建的资源全部 destroy
- 正文写在 `docs/`，且代码先跑通

## 章节

| 章 | 内容 | 验收 |
|---|---|---|
| 00 环境 | GraalVM 25.0.2、Gradle 9.9.3、`dlopen`/`dlsym`、loader 版本 | 原生二进制打印 `1.4.363` |
| 01 Instance | `VkApplicationInfo`/`VkInstanceCreateInfo`、`sType`/`pNext`、`vkCreateInstance`/`vkDestroyInstance`、枚举扩展与层 | 打印扩展与层列表，instance 正常销毁 |
| 02 物理设备 | `vkEnumeratePhysicalDevices`、`VkPhysicalDeviceProperties`、queue family | 打印 Intel Iris Xe、API 版本、队列族与 flags |
| 03 逻辑设备 | `VkDeviceQueueCreateInfo`、`vkCreateDevice`、`vkGetDeviceProcAddr` | device 创建 + 销毁，validation 0 error |
| 04 命令与同步 | command pool、command buffer、`vkQueueSubmit`、fence | 空命令缓冲提交并等待完成 |
| 05 图像与内存 | `VkImage`、`VkDeviceMemory`、bind、layout transition | 64×64 RGBA image 创建成功 |
| 06 渲染通道与管线 | render pass、framebuffer、glslc shader、pipeline | pipeline 创建成功 |
| 07 绘制与回读 | `vkCmdDraw`、copy image to buffer、map、写 PPM | PPM 像素符合预期 |
| 08 收尾 | 资源全销毁、validation 0 error、文档收尾 | 一次完整运行的日志归档 |

## 当前状态

- **V0 完成**：core 指针层重写（`NativeScope`/`CString`/`nullWord`/reified 分配），
  行为与 Ch01 完全一致，日志见 `results/logs/ch01-instance-v0-pointer.log`。
- **00 完成**：原生二进制创建 instance，打印 loader 版本、扩展与层。
- **01 完成**：结构体、`sType`/`pNext`、create/destroy、枚举全部跑通；
  `VK_LAYER_KHRONOS_validation` 已启用，运行 0 条 validation 消息。
- 02 以后未开始。
