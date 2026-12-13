plugins {
    id("com.android.application")
}

android {
    namespace = "com.mahmoud.builder"
    compileSdk = 36

    defaultConfig {
        applicationId = providers.gradleProperty("appId").getOrElse("com.mahmoud.builder")
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("appVersionCode").getOrElse("1").toInt()
        versionName = providers.gradleProperty("appVersionName").getOrElse("0.2")
    }

    signingConfigs {
        create("shared") {
            val b64 = System.getenv("KEYSTORE_B64")
            if (!b64.isNullOrBlank()) {
                val store = File(rootDir, "signing.jks")
                store.writeBytes(java.util.Base64.getDecoder().decode(b64))
                storeFile = store
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS") ?: "builder"
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.findByName("shared") ?: signingConfig
        }
        getByName("release") {
            signingConfig = signingConfigs.findByName("shared")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
