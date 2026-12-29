plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("androidx.room")
}

android {
    namespace = "app.scalebration"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.scalebration"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1-prototype"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

room {
    // One file per database version, needed to write and check migrations.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    // Newer than in the BOM, for the floating toolbar.
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("com.google.dagger:hilt-android:2.61")
    ksp("com.google.dagger:hilt-compiler:2.61")
    implementation("androidx.hilt:hilt-lifecycle-viewmodel-compose:1.4.0")

    testImplementation("junit:junit:4.13.2")
}

// RecordingsTest replays these files, so new ones must trigger the tests again.
tasks.withType<Test>().configureEach {
    inputs.files(rootProject.fileTree("recordings")).withPropertyName("recordings")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
