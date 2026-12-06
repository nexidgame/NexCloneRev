plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Engine virtual BlackBox aktif otomatis bila ada AAR/JAR di app/libs (dibuat oleh workflow dari
// sumber NewBlackbox, lihat .github/workflows/build.yml), ATAU bila properti `engine.dependency`
// terisi (koordinat Maven/JitPack engine lain). Keduanya kosong = build tanpa engine.
val engineDependency: String = (findProperty("engine.dependency") as String?)?.trim().orEmpty()
val localEngineFiles: List<File> = file("libs").listFiles { f -> f.extension == "aar" || f.extension == "jar" }
    ?.sortedBy { it.name }.orEmpty()
val engineEnabled: Boolean = engineDependency.isNotEmpty() || localEngineFiles.isNotEmpty()

android {
    namespace = "com.nex.clone.rev"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nex.clone.rev"
        minSdk = 30          // Android 11
        // Engine virtual umumnya meminta targetSdk rendah (28). Ubah lewat properti `target.sdk` bila perlu.
        targetSdk = (findProperty("target.sdk") as String?)?.trim()?.toIntOrNull()
            ?: if (engineEnabled) 28 else 36
        versionCode = 1
        versionName = "1.0.0"
    }

    sourceSets {
        getByName("main") {
            // Dua varian EngineBridge: tanpa engine (default) atau dengan engine.
            java.srcDir(if (engineEnabled) "src/engine/kotlin" else "src/noengine/kotlin")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false   // engine virtual memakai refleksi; jangan diperkecil
            isShrinkResources = false
            // Ganti dengan signingConfig rilis milik Anda sebelum dipublikasikan.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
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
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("com.google.android.material:material:1.12.0")

    if (engineDependency.isNotEmpty()) {
        implementation(engineDependency)
    }
    if (localEngineFiles.isNotEmpty()) {
        implementation(files(localEngineFiles))
        // Dependensi eksternal milik engine (mis. hidden-api bypass) yang dicatat workflow.
        file("libs/engine-deps.txt").takeIf { it.exists() }?.readLines()
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() && !it.startsWith("#") }
            ?.distinct()
            ?.forEach { implementation(it) }
    }
}
