plugins { kotlin("multiplatform"); kotlin("plugin.serialization") }
val clr = rootDir.parentFile
val source = clr.resolve("external/innertubex/src")
kotlin {
    jvm { mainRun { mainClass = "suite.MainKt" } }
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes"); optIn.add("kotlin.ExperimentalStdlibApi") }
    sourceSets {
        commonMain {
            kotlin.setSrcDirs(listOf(source.resolve("commonMain/kotlin"), clr.resolve("external/quackjs/src/commonMain/kotlin")))
            dependencies {
                api("io.ktor:ktor-client-core:3.6.2")
                api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
                api("io.ktor:ktor-client-content-negotiation:3.6.2")
                api("io.ktor:ktor-client-encoding:3.6.2")
                api("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
            }
        }
        jvmMain {
            kotlin.setSrcDirs(listOf(source.resolve("jvmCommonMain/kotlin"), source.resolve("commonTest/kotlin"), source.resolve("jvmCommonTest/kotlin"),
                clr.resolve("support/runner/common"), clr.resolve("support/runner/jvm"), clr.resolve("artifacts/generated/InnerTubeXTests"), clr.resolve("tests/InnerTubeXTests")))
            dependencies {
                implementation(kotlin("test-junit")); implementation("junit:junit:4.13.2")
                implementation("io.ktor:ktor-client-mock:3.6.2"); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
                implementation("org.slf4j:slf4j-nop:2.0.17")
            }
        }
    }
}
tasks.register("classpath") {
    dependsOn("jvmJar")
    val files = files(tasks.named("jvmJar"), configurations.named("jvmRuntimeClasspath"))
    val out = clr.resolve("artifacts/innertubex-classpath.txt")
    doLast { out.writeText(files.files.joinToString(":")) }
}
