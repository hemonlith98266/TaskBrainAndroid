plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.hemon.taskbrain"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hemon.taskbrain"
        minSdk = 26
        targetSdk = 35
        versionCode = (project.findProperty("buildVersionCode") as String?)?.toIntOrNull() ?: 100
        versionName = (project.findProperty("buildVersionName") as String?) ?: "2.0.0"

        val defaultUpdateToken = (System.getenv("TASKBRAIN_UPDATE_TOKEN")
            ?: (project.findProperty("taskbrainUpdateToken") as String?)
            ?: "").trim().replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "DEFAULT_GITHUB_TOKEN", "\"$defaultUpdateToken\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val fixedKsPath = System.getenv("TASKBRAIN_KEYSTORE_PATH")
    val hasFixedKeystore = !fixedKsPath.isNullOrBlank() && file(fixedKsPath).exists()

    signingConfigs {
        getByName("debug") {
            if (hasFixedKeystore) {
                storeFile = file(fixedKsPath!!)
                storePassword = System.getenv("TASKBRAIN_KEYSTORE_PASS") ?: "taskbrain_debug"
                keyAlias = System.getenv("TASKBRAIN_KEY_ALIAS") ?: "taskbrain_debug"
                keyPassword = System.getenv("TASKBRAIN_KEY_PASS") ?: "taskbrain_debug"
            }
        }
        // Release 沿用同一把固定 keystore，确保真机直接无缝覆盖旧 Debug 包不丢数据
        create("release") {
            if (hasFixedKeystore) {
                storeFile = file(fixedKsPath!!)
                storePassword = System.getenv("TASKBRAIN_KEYSTORE_PASS") ?: "taskbrain_debug"
                keyAlias = System.getenv("TASKBRAIN_KEY_ALIAS") ?: "taskbrain_debug"
                keyPassword = System.getenv("TASKBRAIN_KEY_PASS") ?: "taskbrain_debug"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (hasFixedKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("com.google.android.material:material:1.12.0")

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room (KSP)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // 网络与序列化
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // 本地偏好存储与协程
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
