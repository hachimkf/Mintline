import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.mintline"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.example.mintline"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "1.9.1"

        // Mintline API-Football proxy (see proxy/README.md). Set mintline.proxyUrl in
        // local.properties or as a Gradle property; empty disables Arab/African leagues.
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val proxyUrl = (project.findProperty("mintline.proxyUrl") as String?)
            ?: localProps.getProperty("mintline.proxyUrl") ?: ""
        buildConfigField("String", "MINTLINE_PROXY_URL", "\"$proxyUrl\"")
        // API-Football (API-Sports) key from git-ignored local.properties; empty disables the source
        val apiFootballKey = (project.findProperty("apifootball.key") as String?)
            ?: localProps.getProperty("apifootball.key") ?: ""
        buildConfigField("String", "APIFOOTBALL_KEY", "\"$apiFootballKey\"")
    }

    // Release signing: credentials live in keystore.properties (git-ignored), not in this file.
    val signingProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    signingConfigs {
        if (signingProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
      compose = true
      aidl = false
      buildConfig = true
      shaders = false
    }

    packaging {
      resources {
        excludes += "/META-INF/{AL2.0,LGPL2.1}"
      }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
  coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Material Icons & UI
  implementation(libs.androidx.compose.material.icons.extended)

  // Network & Images
  implementation(libs.coil.compose)
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)

  // Real liquid glass (lens refraction, vibrancy) — github.com/Kyant0/AndroidLiquidGlass, Apache-2.0
  implementation(libs.kyant.backdrop)
}
