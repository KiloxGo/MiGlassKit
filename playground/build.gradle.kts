plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "dev.miglasskit.playground"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "dev.miglasskit.playground"
        minSdk = 30
        targetSdk = 36
        versionCode = 2
        versionName = "0.2-phase1"
    }
}

dependencies {
    implementation(project(":miglass-core"))
}
