plugins {
    // 共享构建逻辑：Kotlin/JVM + Java 25 toolchain
    id("buildsrc.convention.kotlin-jvm")

    // 官方 GraalVM Native Image 插件：nativeCompile / nativeRun
    id("org.graalvm.buildtools.native") version "1.1.20"
}

dependencies {
    implementation(project(":core"))

    testImplementation(kotlin("test"))
    // Gradle 9 不再自动带 launcher，漏了会报 “no tests found”
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.1")
}


graalvmNative {
    binaries {
        named("main") {
            mainClass.set("com.sorrime.book.HelloVulkanKt")
            imageName.set("HelloVulkanKt")
            buildArgs.add("--no-fallback")
        }
        listOf("chapter01").forEach {
            register(it) {
                mainClass.set("com.sorrime.book.${it.replaceFirstChar { it.uppercase() }}Kt")
                imageName.set(it.replaceFirstChar { it.uppercase() })
                buildArgs.add("--no-fallback")
            }
        }
    }
}
