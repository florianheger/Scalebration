plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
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

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")

    testImplementation("junit:junit:4.13.2")
}

// RecordingsTest replays these files, so new ones must trigger the tests again.
tasks.withType<Test>().configureEach {
    inputs.files(rootProject.fileTree("recordings")).withPropertyName("recordings")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
