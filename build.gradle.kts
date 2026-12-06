// Top-level build file: declares which versions of the Android and Kotlin
// build tools the app module (below, in app/build.gradle.kts) is allowed to
// use. `apply false` here just means "make this version available" — the
// actual module opts into using it.
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
