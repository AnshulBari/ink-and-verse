// Top-level build file. Plugin versions live in gradle/libs.versions.toml;
// modules apply the plugins they need.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
