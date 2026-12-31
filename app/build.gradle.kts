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

val adSlotId: String = providers.gradleProperty("KAVEH_AD_SLOT_ID")
    .orElse(providers.environmentVariable("KAVEH_AD_SLOT_ID"))
    .orElse("")
    .get()

val aiBaseUrl: String = providers.gradleProperty("KAVEH_AI_BASE_URL")
    .orElse(providers.environmentVariable("KAVEH_AI_BASE_URL"))
    .orElse("")
    .get()

android {
    namespace = "ir.kaveh.browser"
    compileSdk = 35

    defaultConfig {
        // Public app id requested for Kaveh. The Kotlin namespace stays ir.kaveh.browser so the
        // source tree remains stable while the installed package (and signing identity) is
        // ir.kaveh.bor.
        applicationId = "ir.kaveh.bor"
        minSdk = 26
        targetSdk = 35
        versionCode = 23
        versionName = "1.9.1"

        buildConfigField("String", "BILLING_BASE_URL", quoted(billingBaseUrl.trim()))
        buildConfigField("String", "AD_SLOT_ID", quoted(adSlotId.trim()))
        buildConfigField("String", "AI_BASE_URL", quoted(aiBaseUrl.trim()))
    }

    signingConfigs {
        val keyStorePath = System.getenv("KAVEH_KEYSTORE_FILE")
        if (!keyStorePath.isNullOrBlank() && file(keyStorePath).exists()) {
            val storePasswordValue = System.getenv("KAVEH_KEYSTORE_PASSWORD")
            val keyPasswordValue = System.getenv("KAVEH_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
                ?: storePasswordValue
            create("release") {
                storeFile = file(keyStorePath)
                storePassword = storePasswordValue
                // Default alias matches the requested signing/scaling identity unless explicitly
                // overridden by KAVEH_KEY_ALIAS.
                keyAlias = System.getenv("KAVEH_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "ir.kaveh.bor"
                keyPassword = keyPasswordValue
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
        jniLibs {
            // The bundled Xray/Go core is large; keep native libraries compressed so the
            // single universal APK stays below GitHub's per-file size limit for releases.
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(files("libs/libxray.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.zxing.core)
    implementation(libs.zxing.embedded)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
