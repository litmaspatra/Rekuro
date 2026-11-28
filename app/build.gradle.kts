import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Release signing is optional at the Gradle level -- if keystore.properties
// doesn't exist (e.g. on a fresh checkout, or in CI without secrets), the
// release build type simply builds unsigned rather than failing the whole
// build. See keystore.properties.example for what to fill in once you've
// generated a real keystore (Android Studio: Build > Generate Signed App Bundle).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val hasKeystoreConfig = keystorePropertiesFile.exists()
val keystoreProperties = Properties().apply {
    if (hasKeystoreConfig) load(FileInputStream(keystorePropertiesFile))
}

android {
    namespace = "com.rekuro.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.rekuro.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    }

    signingConfigs {
        if (hasKeystoreConfig) {
            create("release") {
                val configuredStoreFile = System.getenv("REKURO_KEYSTORE_FILE")
                    ?: (keystoreProperties["storeFile"] as String)
                        .trim()
                        .trim('"')
                        .replace('\\', '/')
                storeFile = file(configuredStoreFile)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasKeystoreConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
    lint {
        disable += "NullSafeMutableLiveData"
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Room schema export (used for migration validation / testing).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

@Suppress("DEPRECATION")
android.applicationVariants.all {
    if (buildType.name == "release") {
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
                "rekuro-release.apk"
        }
    }
}

dependencies {
    // Core
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("sh.calvin.reorderable:reorderable:2.4.3")
    // Compose (via BOM)
    implementation(platform("androidx.compose:compose-bom:2026.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.9.7")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room
    implementation("androidx.room:room-runtime:2.7.1")
    implementation("androidx.room:room-ktx:2.7.1")
    ksp("androidx.room:room-compiler:2.7.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Kotlinx datetime (LocalDate handling, more reliable than java.time on API 26 edge cases)
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.1")

    // Kotlinx serialization (used by Room TypeConverters for JSON lists)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // Home screen widget: classic AppWidgetProvider + RemoteViews (android.widget
    // is part of the platform SDK, no extra library needed).

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.room:room-testing:2.7.1")
}
