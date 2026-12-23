plugins { kotlin("jvm"); application }
val clr = rootDir.parentFile
sourceSets.main {
    kotlin.setSrcDirs(listOf(clr.resolve("external/quackjs/src/commonMain/kotlin"), clr.resolve("external/quackjs/src/commonTest/kotlin"),
        clr.resolve("support/runner/common"), clr.resolve("support/runner/jvm"), clr.resolve("artifacts/generated/QuackJsTests"), clr.resolve("tests/QuackJsTests")))
}
kotlin.sourceSets.main {
    // Only the parity test against the recorded players; the others need a JavaScript engine from Java.
    kotlin.srcDir(clr.resolve("external/quackjs/src/jvmTest/kotlin"))
    kotlin.exclude { it.file.path.contains("/jvmTest/") && it.file.isFile && it.file.name !in setOf("PlayerParityTest.kt", "PlayerFixtures.kt") }
}
dependencies { implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0") }
dependencies { implementation(kotlin("test-junit")); implementation("junit:junit:4.13.2") }
application { mainClass = "suite.MainKt" }
