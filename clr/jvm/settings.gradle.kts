// The JVM side of the comparison: the same sources, tests and runner, compiled by Kotlin/JVM.
pluginManagement { repositories { gradlePluginPortal(); mavenCentral(); google() } }
dependencyResolutionManagement { repositories { mavenCentral(); google() } }
rootProject.name = "metrolist-clr-jvm"
include("quackjs", "innertubex")
