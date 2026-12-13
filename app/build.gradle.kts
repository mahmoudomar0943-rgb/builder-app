plugins {
    id("com.android.application")
}

android {
    namespace = "com.mahmoud.builder"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mahmoud.builder"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
