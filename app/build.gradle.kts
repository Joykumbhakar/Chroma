import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    kotlin("plugin.serialization")
    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin")
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("DATABASE_URL")
    ignoreList.add("sdk.*")
}

android {
    namespace = "com.chroma.studio"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.chroma.studio"
        minSdk = 26 // Haze blur needs 26+ for best results (uses RenderEffect on 31+, fallback below)
        targetSdk = 34
        versionCode = 67
        versionName = "1.9.11"

        ndk {
            abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a", "x86_64"))
        }
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/INDEX.LIST",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE",
                "/META-INF/LICENSE.txt",
                "/META-INF/license.txt",
                "/META-INF/NOTICE",
                "/META-INF/NOTICE.txt",
                "/META-INF/notice.txt",
                "/META-INF/*.kotlin_module",
                "DebugProbesKt.bin"
            )
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    signingConfigs {
        val keystorePropertiesFile = rootProject.file("keystore.properties")
        if (keystorePropertiesFile.exists()) {
            val props = Properties().apply {
                keystorePropertiesFile.inputStream().use { load(it) }
            }
            val releaseStore = rootProject.file(props.getProperty("storeFile", "oscellion-release.jks"))
            if (releaseStore.exists()) {
                create("release") {
                    storeFile = releaseStore
                    storePassword = props.getProperty("storePassword")
                    keyAlias = props.getProperty("keyAlias")
                    keyPassword = props.getProperty("keyPassword")
                }
            }
        }
        if (file("${rootDir}/debug.keystore").exists()) {
            create("debugConfig") {
                storeFile = file("${rootDir}/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            if (file("${rootDir}/debug.keystore").exists()) {
                signingConfig = signingConfigs.getByName("debugConfig")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning != null) {
                signingConfig = releaseSigning
            } else if (file("${rootDir}/debug.keystore").exists()) {
                signingConfig = signingConfigs.getByName("debugConfig")
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_SELF_OTA", "true")
            buildConfigField("boolean", "ENABLE_SYSTEM_APP_LOCKER", "true")
            buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "false")
            buildConfigField("String", "PUSH_DISPATCH_URL", "\"https://oscellion.vercel.app/api/push/dispatch\"")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_SELF_OTA", "false")
            buildConfigField("boolean", "ENABLE_SYSTEM_APP_LOCKER", "false")
            buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "true")
            buildConfigField("String", "PUSH_DISPATCH_URL", "\"https://oscellion.vercel.app/api/push/dispatch\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // composeOptions removed for Kotlin 2.0

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    
    configurations.all {
        resolutionStrategy {
            force("io.ktor:ktor-client-core:2.3.12")
            force("io.ktor:ktor-client-okhttp:2.3.12")
            force("io.ktor:ktor-client-content-negotiation:2.3.12")
            force("io.ktor:ktor-serialization-kotlinx-json:2.3.12")
            force("io.ktor:ktor-client-websockets:2.3.12")
            force("io.ktor:ktor-serialization-kotlinx:2.3.12")
            force("io.ktor:ktor-serialization:2.3.12")
            force("io.ktor:ktor-events:2.3.12")
            force("io.ktor:ktor-websocket-serialization:2.3.12")
            force("io.ktor:ktor-client-logging:2.3.12")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-process:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.core:core-ktx:1.13.1")
    
    // Coil for image loading
    implementation("io.coil-kt:coil-compose:2.6.0")
    // Coil video thumbnail support
    implementation("io.coil-kt:coil-video:2.6.0")

    // Jetpack Media3 — ExoPlayer for Flash Feed video playback
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.media3:media3-common:1.3.1")
    implementation("androidx.media3:media3-database:1.3.1")

    // Haze - glassmorphism / backdrop blur for Jetpack Compose
    // https://github.com/chrisbanes/haze
    implementation("dev.chrisbanes.haze:haze:0.7.3")
    implementation("dev.chrisbanes.haze:haze-materials:0.7.3")

    // Lottie
    implementation("com.airbnb.android:lottie-compose:6.3.0")

    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("androidx.palette:palette-ktx:1.0.0")
    
    implementation("com.composables:icons-lucide:1.1.0")

    // Gson for work serialization
    implementation("com.google.code.gson:gson:2.10.1")

    // Firebase & Google Auth
    implementation(platform("com.google.firebase:firebase-bom:34.15.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.github.webrtc-sdk:android:104.5112.09")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    
    // Firebase AI Logic (Gemini Developer API compatible) & App Check
    implementation("com.google.firebase:firebase-ai")
    implementation("com.google.firebase:firebase-appcheck-playintegrity")

    // Network for Gemini API
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // Supabase & Kotlin Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.1")
    implementation(platform("io.github.jan-tennert.supabase:bom:2.2.3"))
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:realtime-kt")
    implementation("io.github.jan-tennert.supabase:storage-kt")
    implementation("io.ktor:ktor-client-okhttp:2.3.12") // Ktor client for Supabase
    implementation("io.ktor:ktor-client-content-negotiation:2.3.12")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.12")

    // QR Code Generation
    implementation("com.google.zxing:core:3.5.3")

    // FFmpeg for Pro Video Editor Rendering
    implementation("com.github.microshow:RxFFmpeg:4.9.0")

    // CameraX for Apple iOS Style In-App Camera
    val cameraxVersion = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    // MLKit Selfie Segmentation for Live Green-Screen Remix
    implementation("com.google.mlkit:segmentation-selfie:16.0.0-beta6")

    // WorkManager for offline resumable post/flash/story uploads
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
}

val verifyNoEmbeddedServiceAccountKey by tasks.registering {
    doLast {
        val assetDirs = listOf(
            file("src/main/assets"),
            file("src/direct/assets"),
            file("src/play/assets")
        ).filter { it.exists() }
        assetDirs.forEach { dir ->
            dir.walkTopDown().filter { it.isFile && it.name.contains("serviceAccount", ignoreCase = true) }.forEach { bad ->
                throw GradleException("Security violation: Embedded service account key found at ${bad.absolutePath}. Remove it before building.")
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(verifyNoEmbeddedServiceAccountKey)
}
