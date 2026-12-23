package dev.drewhamilton.poko

// Upstream's compiler plugin would generate equals, hashCode and toString.
@Target(AnnotationTarget.CLASS)
annotation class Poko {
    @Target(AnnotationTarget.PROPERTY)
    annotation class ReadArrayContent
}
