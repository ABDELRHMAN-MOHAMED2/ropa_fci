// Ropa - root build file.
// Version catalog holds every coordinate; this file only wires plugins.
// NOTE: AGP 9 ships built-in Kotlin support - do NOT apply org.jetbrains.kotlin.android.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
