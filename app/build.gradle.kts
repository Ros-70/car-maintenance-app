import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Read the single version.properties file at the repo root, so the version
// shown in the app and the version baked into the built APK's filename (set
// in .github/workflows/build.yml) can never drift apart.
val versionProps = Properties().apply {
    load(rootProject.file("version.properties").inputStream())
}
val appVersionName: String = versionProps.getProperty("VERSION_NAME")
val appVersionCode: Int = versionProps.getProperty("VERSION_CODE").toInt()

android {
    namespace = "com.ros70.carmaintenance"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ros70.carmaintenance"
        minSdk = 24
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        // A release signing key is only configured when the four
        // environment variables below are present (GitHub Actions sets
        // these from the repo's encrypted secrets — see
        // .github/workflows/build.yml and HANDOVER.md for exactly which
        // secrets to add and why). Building a plain debug APK locally,
        // without any of this set up, still works fine.
        val storeFilePath = System.getenv("CMA_KEYSTORE_PATH")
        if (!storeFilePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("CMA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CMA_KEY_ALIAS")
                keyPassword = System.getenv("CMA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
}
