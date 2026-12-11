import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("app.cash.paparazzi") version "1.3.4"
}

android {
    namespace = "com.igold.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.igold.app"
        minSdk = 24
        targetSdk = 34
        // 版本号规则：十二进制，每位 0~11，满 12 向前进 1
        // 1.0.0 (十二进制) = 1*144 + 0*12 + 0 = 144
        versionCode = 159
        versionName = "1.1.1"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.11"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // 签名信息不写进仓库：放在 local.properties（已 gitignore）或环境变量里
    // igold.storeFile / igold.storePassword / igold.keyAlias / igold.keyPassword
    val localProps = Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun prop(key: String, env: String): String? =
        localProps.getProperty(key) ?: System.getenv(env)

    val keystoreFile = rootProject.file(
        localProps.getProperty("igold.storeFile") ?: "igold-release.jks"
    )

    signingConfigs {
        create("igold") {
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = prop("igold.storePassword", "IGOLD_STORE_PASSWORD")
                keyAlias = prop("igold.keyAlias", "IGOLD_KEY_ALIAS") ?: "igold"
                keyPassword = prop("igold.keyPassword", "IGOLD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            // 本地没有 keystore 时退化为未签名构建，方便只编译不打包
            signingConfig = if (keystoreFile.exists()) signingConfigs.getByName("igold") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.05.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}