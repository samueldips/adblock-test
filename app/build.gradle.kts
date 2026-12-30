plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.dips.adblocktest"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dips.adblocktest"
        minSdk = 24
        targetSdk = 35
        versionCode = 15
        versionName = "2.0"
    }

    buildTypes {
        release {
            // Ad SDKs rely on reflection; keep R8 off until verified on device.
            isMinifyEnabled = false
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

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1}", "META-INF/versions/9/previous-compilation-data.bin")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // ---- Ad networks (all test mode / test placements) ----
    implementation(libs.ads.admob)
    implementation(libs.ads.unity)
    implementation(libs.ads.ironsource)
    implementation(libs.ads.inmobi)
    implementation(libs.ads.chartboost)
    implementation(libs.ads.startio)
    implementation(libs.ads.vungle)

    // ---- Play In-App Updates & Review ----
    implementation(libs.play.app.update)
    implementation(libs.play.review)

    testImplementation("junit:junit:4.13.2")
}
