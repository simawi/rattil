plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.noorquran.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.noorquran.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "1.2.4"
    }

    val keystoreFile = System.getenv("KEYSTORE_FILE")
    val hasReleaseKeystore = !keystoreFile.isNullOrBlank() && file(keystoreFile).exists()
    // Fallback debug keystore generated into the build directory (CI has no
    // ~/.android/debug.keystore). Test signing only — never for Google Play.
    val fallbackKeystore = layout.buildDirectory.file("generated/debug.keystore").get().asFile
    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            } else {
                storeFile = fallbackKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

if (System.getenv("KEYSTORE_FILE").isNullOrBlank() ||
    !file(System.getenv("KEYSTORE_FILE")).exists()
) {
    val fallbackKeystore = layout.buildDirectory.file("generated/debug.keystore").get().asFile
    val generateDebugKeystore = tasks.register<Exec>("generateDebugKeystore") {
        outputs.file(fallbackKeystore)
        onlyIf { !fallbackKeystore.exists() }
        doFirst { fallbackKeystore.parentFile.mkdirs() }
        val keytool = File(System.getProperty("java.home"), "bin/keytool").absolutePath
        commandLine(
            keytool, "-genkeypair", "-v",
            "-keystore", fallbackKeystore.absolutePath,
            "-storepass", "android",
            "-alias", "androiddebugkey",
            "-keypass", "android",
            "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
            "-dname", "CN=Android Debug,O=Android,C=US"
        )
    }
    tasks.matching { it.name.startsWith("validateSigning") }
        .configureEach { dependsOn(generateDebugKeystore) }
}

// Surface Kotlin compiler diagnostics as GitHub Actions annotations.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    logging.addStandardErrorListener { message ->
        val text = message.toString().trim()
        if (text.startsWith("e:") || text.contains("error:")) {
            println(
                "::error::KOTLIN " + text.replace("%", "%25")
                    .replace("\r", "%0D").replace("\n", "%0A")
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    val media3Version = "1.4.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-session:$media3Version")
    implementation("androidx.media3:media3-common:$media3Version")

    implementation("androidx.documentfile:documentfile:1.0.1")

    // Background recitation downloads (foreground, resumable).
    implementation("androidx.work:work-runtime-ktx:2.9.0")
}
