import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "me.anshulbari.inkandverse"
    // Compose BOM 2026.12 requires compiling against API 37.1+.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "me.anshulbari.inkandverse"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Release signing lives outside the repo: point
    // -PinkKeystoreProperties=/path/to/keystore.properties (or the
    // INK_KEYSTORE_PROPERTIES env var) at a properties file holding
    // storeFile/storePassword/keyAlias/keyPassword. Without it the
    // release build is unsigned, which is what CI produces — the key
    // itself is never committed (see .gitignore).
    val keystorePropertiesPath: String? =
        (project.findProperty("inkKeystoreProperties") as String?)
            ?: System.getenv("INK_KEYSTORE_PROPERTIES")
    val keystoreProperties = keystorePropertiesPath?.let { path ->
        val file = File(path)
        if (file.isFile) {
            Properties().apply { file.inputStream().use { load(it) } }
                .also { props ->
                    // storeFile may be relative to the properties file.
                    val store = File(props.getProperty("storeFile"))
                    if (!store.isAbsolute) {
                        props.setProperty(
                            "storeFile",
                            File(file.parentFile, store.path).path,
                        )
                    }
                }
        } else {
            null
        }
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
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

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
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
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Lets DAO tests run the real SQLite engine on the host JVM.
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    testImplementation(libs.mockito.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
}

// Exported Room schemas are committed: migration tests and future
// migrations are written against them, never against memory.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// MigrationTestHelper reads exported schemas from androidTest assets.
android {
    sourceSets {
        getByName("androidTest") {
            assets.srcDir("$projectDir/schemas")
        }
    }
}
