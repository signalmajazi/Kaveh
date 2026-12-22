import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

fun quoted(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val billingBaseUrl: String = providers.gradleProperty("KAVEH_BILLING_BASE_URL")
    .orElse(providers.environmentVariable("KAVEH_BILLING_BASE_URL"))
    .orElse("")
    .get()

android {
    namespace = "ir.kaveh.browser"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.kaveh.browser"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "BILLING_BASE_URL", quoted(billingBaseUrl.trim()))
        buildConfigField("String", "TOR_STORAGE", quoted(""))
    }

    signingConfigs {
        val keyStorePath = System.getenv("KAVEH_KEYSTORE_FILE")
        if (!keyStorePath.isNullOrBlank() && file(keyStorePath).exists()) {
            create("release") {
                storeFile = file(keyStorePath)
                storePassword = System.getenv("KAVEH_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KAVEH_KEY_ALIAS")
                keyPassword = System.getenv("KAVEH_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.webkit)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
