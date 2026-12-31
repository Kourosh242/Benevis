// Top-level build file for Benevis.
// Toolchain pins (verified against official sources, see docs/DEVELOPMENT.md):
//   Android Gradle Plugin 9.4.0, Gradle 9.6.0 (wrapper), JDK 17,
//   SDK Build Tools 36.0.0, NDK 28.2.13676358. Kotlin is built into AGP 9.x
//   (the org.jetbrains.kotlin.android plugin must NOT be applied).

plugins {
    id("com.android.application") version "9.4.0" apply false
}
