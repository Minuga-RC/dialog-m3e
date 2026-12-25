import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "lk.dialog.m3e"
    compileSdk = 37

    val envConfig = mutableMapOf<String, String>()
    listOf(rootProject.file("local.properties"), rootProject.file(".env")).forEach { file ->
        if (file.exists()) {
            file.readLines().forEach { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEach
                val eq = line.indexOf('=')
                if (eq > 0) {
                    val k = line.substring(0, eq).trim()
                    val v = line.substring(eq + 1).trim()
                        .removeSurrounding("\"")
                        .removeSurrounding("'")
                    if (k.isNotEmpty()) envConfig[k] = v
                }
            }
        }
    }
    fun cfg(key: String): String =
        (System.getenv(key) ?: envConfig[key] ?: "")
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")

    defaultConfig {
        applicationId = "lk.dialog.m3e"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "DIALOG_SSO_DECRYPT_KEY", "\"${cfg("DIALOG_SSO_DECRYPT_KEY")}\"")
        buildConfigField("String", "DIALOG_SSO_DECRYPT_IV", "\"${cfg("DIALOG_SSO_DECRYPT_IV")}\"")
        buildConfigField("String", "DIALOG_APP_KEY", "\"${cfg("DIALOG_APP_KEY")}\"")
        buildConfigField("String", "DIALOG_CERT_PREFIX", "\"${cfg("DIALOG_CERT_PREFIX")}\"")
        buildConfigField("String", "DIALOG_CERT_SUFFIX", "\"${cfg("DIALOG_CERT_SUFFIX")}\"")
        buildConfigField("String", "DIALOG_PAY_RSA_PUBLIC_KEY_B64", "\"${cfg("DIALOG_PAY_RSA_PUBLIC_KEY_B64")}\"")
    }

    signingConfigs {
        val ksPropsFile = rootProject.file("keystore.properties")
        if (ksPropsFile.exists()) {
            val props = Properties().apply { ksPropsFile.inputStream().use(::load) }
            create("release") {
                storeFile = rootProject.file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "DebugProbesKt.bin"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")

    // Compose UI + Material 3 Expressive (1.5.0 via BOM)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.graphics:graphics-shapes:1.1.0")

    // Networking & Serialization
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Image loading (Coil 3)
    implementation("io.coil-kt.coil3:coil-compose:3.6.3")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.6.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
