# vulkan-by-hand

本仓库只产出原生可执行文件，不在 JVM 上运行 Vulkan：

* `./gradlew :book_contents:nativeCompile` — 生成 `main` binary，
  产物在 `book_contents/build/native/nativeCompile/vulkan-by-hand`
* `./gradlew :book_contents:nativeRun` — 构建并运行 `main` binary
* `./gradlew :book_contents:nativeChapter01Compile` / `nativeChapter01Run` —
  Chapter 01 的独立产物，在 `book_contents/build/native/nativeChapter01Compile/chapter01`
* `./gradlew :book_contents:nativeTest` — native 测试
* `./gradlew build` — 只编译 JVM 产物（不包含 native-image）
* `./gradlew clean` — 清理构建输出

需要 GraalVM CE 25.0.2（默认 `~/.jdks/graalvm-ce-25.0.2`，可用 `GRAALVM_HOME`
覆盖），以及 `vulkan-headers` / `vulkan-icd-loader` / `vulkan-validation-layers`。

Note the usage of the Gradle Wrapper (`./gradlew`).
This is the suggested way to use Gradle in production projects.

[Learn more about the Gradle Wrapper](https://docs.gradle.org/current/userguide/gradle_wrapper.html).

[Learn more about Gradle tasks](https://docs.gradle.org/current/userguide/command_line_interface.html#common_tasks).

本仓库只有两个模块：`core`（手写 Vulkan 引擎）与 `book_contents`（教程章节入口，简称 `book`）。
The shared build logic was extracted to a convention plugin located in `buildSrc`.

This project uses a version catalog (see `gradle/libs.versions.toml`) to declare and version dependencies
and both a build cache and a configuration cache (see `gradle.properties`).