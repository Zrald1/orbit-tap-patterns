plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.example.orbittap"
    compileSdk = 35

    val releaseStoreFilePath = System.getenv("RELEASE_KEYSTORE_FILE").orEmpty()
    val releaseStorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD").orEmpty()
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS").orEmpty()
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD").orEmpty()
    val hasReleaseSigning = releaseStoreFilePath.isNotBlank() &&
        releaseStorePassword.isNotBlank() &&
        releaseKeyAlias.isNotBlank() &&
        releaseKeyPassword.isNotBlank()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.example.orbittap"
        minSdk = 35
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters.add("arm64-v8a")
            abiFilters.add("x86_64")
        }
    }

    flavorDimensions += "runtime"
    productFlavors {
        create("pico") {
            dimension = "runtime"
        }
        create("android") {
            dimension = "runtime"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasReleaseSigning) {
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    "picoImplementation"(platform(libs.spatial.bom))
    "picoImplementation"(libs.spatial.core)
    "picoImplementation"(libs.spatial.ui.platform)
    "picoImplementation"(libs.spatial.ui.foundation)
    "picoImplementation"(libs.spatial.ui.design)
    "picoImplementation"(libs.spatial.ui.sense)
    "picoImplementation"(libs.spatial.ui.tracking)
    implementation(libs.androidx.ui.tooling)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.appcompat)
    "androidImplementation"("androidx.activity:activity-compose:1.9.3")
    "androidImplementation"(platform("androidx.compose:compose-bom:2024.12.01"))
    "androidImplementation"("androidx.compose.ui:ui")
    "androidImplementation"("androidx.compose.foundation:foundation")
    "androidImplementation"("androidx.compose.material3:material3")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.ui.tooling.preview)
}

configurations.matching { it.name.startsWith("pico") }.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
