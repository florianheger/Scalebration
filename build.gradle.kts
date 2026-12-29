plugins {
    id("com.android.application") version "9.5.3" apply false
    // Must match the Kotlin version bundled with the Android Gradle Plugin.
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.16" apply false
    id("com.google.dagger.hilt.android") version "2.61" apply false
    id("androidx.room") version "2.8.5" apply false
}
