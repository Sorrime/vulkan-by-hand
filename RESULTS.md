# RESULTS — 当前进度

## 已验证

| 项 | 结果 | 证据 |
|---|---|---|
| Gradle | 9.9.3 | `./gradlew --version` |
| GraalVM | CE 25.0.2 / native-image 25.0.2 | `native-image --version` |
| Vulkan loader | 1.4.363 | 原生产物输出 |
| validation layer | 1.4.363，已启用 | `validation layer: VK_LAYER_KHRONOS_validation (on)`，运行 0 条 validation 消息 |
| Instance | 创建成功 | 26 个 instance extension、8 个 layer |
| native 产物 | 不依赖 JVM | `book_contents/build/native/nativeCompile/vulkan-by-hand` |
| 构建方式 | 官方 native-gradle-plugin 1.1.20 | `nativeCompile` / `nativeRun` |

## 原始日志

- `results/logs/ch01-instance-v0-pointer.log`（V0 指针层重写后，行为与重写前一致）

`results/logs/ch01-instance.log`（2026-12-04，Intel Iris Xe，Mesa 26.2.6）：

```
loader version: 1.4.363
validation layer: VK_LAYER_KHRONOS_validation (on)
instance extensions: 26
  - VK_KHR_device_group_creation
  - VK_KHR_display
  ...
instance layers: 8
  - VK_LAYER_MESA_device_select
  - VK_LAYER_KHRONOS_profiles
  - VK_LAYER_KHRONOS_validation
OK
```

## 未验证

- 物理设备、逻辑设备、命令提交、图像、管线：未开始。
- validation 目前是“无消息”而非“有报文捕获”：还没接 `VK_EXT_debug_utils`
  回调，输出走的是层默认的 stderr。后面做渲染时再决定是否加 messenger。
- 性能数据：没有，也不做。

## 模块

- `core/`：纯 Kotlin 手写 Vulkan 引擎
- `book_contents/`：章节入口，`Chapter01.kt` 负责 instance 创建、枚举与 validation
