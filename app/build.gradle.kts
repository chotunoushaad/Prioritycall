import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)                 // Room annotation processor
}

android {
    namespace  = "com.prioritycall"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.prioritycall"
        minSdk        = 26          // ANSWER_PHONE_CALLS requires API 26 (PRD §26)
        targetSdk     = 34
        versionCode   = 2
        versionName   = "1.0-phase1"
    }

    signingConfigs {
        create("release") {
            val localProps = Properties().apply {
                val localPropsFile = rootProject.file("local.properties")
                if (localPropsFile.exists()) {
                    FileInputStream(localPropsFile).use { load(it) }
                }
            }

            val keystoreProp = (project.findProperty("RELEASE_STORE_FILE") as? String)
                ?: System.getenv("RELEASE_STORE_FILE")
                ?: localProps.getProperty("RELEASE_STORE_FILE")
            val keystoreFile = if (keystoreProp != null) rootProject.file(keystoreProp) else rootProject.file("keystore/release.jks")

            val storePass = (project.findProperty("RELEASE_STORE_PASSWORD") as? String)
                ?: System.getenv("RELEASE_STORE_PASSWORD")
                ?: localProps.getProperty("RELEASE_STORE_PASSWORD")

            val alias = (project.findProperty("RELEASE_KEY_ALIAS") as? String)
                ?: System.getenv("RELEASE_KEY_ALIAS")
                ?: localProps.getProperty("RELEASE_KEY_ALIAS")

            val keyPass = (project.findProperty("RELEASE_KEY_PASSWORD") as? String)
                ?: System.getenv("RELEASE_KEY_PASSWORD")
                ?: localProps.getProperty("RELEASE_KEY_PASSWORD")

            if (keystoreFile.exists() && !storePass.isNullOrBlank() && !alias.isNullOrBlank() && !keyPass.isNullOrBlank()) {
                storeFile = keystoreFile
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false   // flip to true before Play Store submission (see Step 6 guide)
            val releaseConfig = signingConfigs.findByName("release")
            if (releaseConfig?.storeFile?.exists() == true) {
                signingConfig = releaseConfig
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

    kotlinOptions { jvmTarget = "11" }

    // Makes android.util.Log and other Android stubs return 0/null in JVM tests
    // instead of throwing "Method not implemented". No Robolectric needed.
    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }

    buildFeatures { compose = true }

    // Compose compiler version must match Kotlin version.
    // Kotlin 1.9.24 -> Compose Compiler 1.5.14 (official compatibility table).
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    implementation(libs.androidx.core.ktx)

    // ── Room ────────────────────────────────────────────────────────────────
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)          // suspend + Flow extensions
    ksp(libs.room.compiler)                // annotation processor (KSP, not KAPT)

    // ── Compose (BOM pins all compose artifact versions) ────────────────────
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.foundation)              // LazyColumn, statusBarsPadding
    implementation(libs.compose.animation)               // AnimatedVisibility, slideIn/out
    debugImplementation(libs.compose.ui.tooling)

    // ── Navigation / Activity / Lifecycle ────────────────────────────────────
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)     // collectAsStateWithLifecycle()

    // ── Coroutines ───────────────────────────────────────────────────────────
    implementation(libs.coroutines.android)

    // ── Number Matching ──────────────────────────────────────────────────────
    implementation(libs.libphonenumber)

    // ── Unit tests (JVM only — no device required) ───────────────────────────
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.2.1")
}
