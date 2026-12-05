plugins {
    // 共享构建逻辑：Kotlin/JVM + Java 25 toolchain
    id("buildsrc.convention.kotlin-jvm")
}

kotlin {
    compilerOptions {
        // Kotlin 对 Java platform type 会插 Intrinsics 空检查，把 Word 当 Object 传，
        // native-image 会直接报错。与 C 接口互操作时关掉这些断言。
        freeCompilerArgs.addAll(
            "-Xno-call-assertions",
            "-Xno-param-assertions",
            "-Xno-receiver-assertions",
        )
    }
}

dependencies {
    // GraalVM Native Image 的 C 接口注解（@CContext / @CFunction / @CStruct / @CConstant）
    implementation("org.graalvm.sdk:nativeimage:25.0.2")
}
