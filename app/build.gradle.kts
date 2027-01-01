plugins {
    id("com.android.application")
}

// Benevis ships debug builds only: there is no release build type and no
// release key configuration. CI builds the debug variant, which keeps
// the ".debug" applicationId suffix below and uses the standard debug key.
android {
    namespace = "io.github.kourosh242.benevis"
    compileSdk = 36

    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.kourosh242.benevis"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // One APK per ABI, plus a universal APK that carries both ABIs.
    // The universal APK is the safe choice: it installs on any supported device.
    // Per-ABI APKs are smaller. Use arm64-v8a on 64-bit phones, armeabi-v7a on 32-bit.
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = true
        }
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
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")

    testImplementation("junit:junit:4.13.2")
    // The JVM test runner has no Android org.json; this is the real implementation.
    testImplementation("org.json:json:20240303")
}
