import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val signingProps = Properties().apply {
    val f = file("signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun envOrProp(name: String): String? =
    System.getenv(name) ?: signingProps.getProperty(name)

android {
    namespace = "io.github.kourosh242.benevis"
    compileSdk = 36

    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.kourosh242.benevis"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // One universal APK carrying both 32-bit and 64-bit ARM ABIs.
        // The test phone (Galaxy A13) runs a 32-bit userspace, so
        // armeabi-v7a must be present; arm64-v8a is for 64-bit devices.
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            val storeFilePath = envOrProp("SIGNING_STORE_FILE")
            val storePassword = envOrProp("SIGNING_STORE_PASSWORD")
            val keyAlias = envOrProp("SIGNING_KEY_ALIAS")
            val keyPassword = envOrProp("SIGNING_KEY_PASSWORD")
            if (!storeFilePath.isNullOrBlank() && !storePassword.isNullOrBlank() &&
                !keyAlias.isNullOrBlank() && !keyPassword.isNullOrBlank()
            ) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = file(storeFilePath)
                    this.storePassword = storePassword
                    this.keyAlias = keyAlias
                    this.keyPassword = keyPassword
                }
            }
            // If the signing secrets are absent, the release build falls back
            // to the debug keystore. CI labels such an APK clearly.
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        jniLibs {
            // sherpa-onnx ships libonnxruntime.so + libsherpa-onnx-jni.so.
            // Keep both; never strip the JNI entry points.
            useLegacyPackaging = false
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}
