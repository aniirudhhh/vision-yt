import org.gradle.api.tasks.Copy
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use { load(it) }
    }
}
fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val supabaseUrl = localProperties.getProperty("supabase.url")
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: System.getenv("SUPABASE_URL").orEmpty().trim()
val supabasePublishableKey = localProperties.getProperty("supabase.publishableKey")
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: System.getenv("SUPABASE_PUBLISHABLE_KEY").orEmpty().trim()

plugins {
    id("com.android.application")
    id("com.mikepenz.aboutlibraries.plugin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val generatedLegalAssets = layout.buildDirectory.dir("generated/legalAssets")
val copyLegalDocuments by tasks.registering(Copy::class) {
    from(
        rootProject.file("TERMS_AND_CONDITIONS.md"),
        rootProject.file("PRIVACY_POLICY.md"),
        rootProject.file("FAQ.md"),
    )
    into(generatedLegalAssets.map { it.dir("legal") })
}

android {
    namespace = "com.nuvioyt.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nuvioyt.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 34
        versionName = "0.4.0-rc.1"
        buildConfigField("String", "SUPABASE_URL", buildConfigString(supabaseUrl))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigString(supabasePublishableKey))
    }

    val releaseKeystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
    val releaseKeystorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")
    val hasReleaseSigning = !releaseKeystorePath.isNullOrBlank() &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank() &&
        file(releaseKeystorePath).exists()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    val disableMinify = (project.findProperty("disableMinify") as? String)?.toBoolean() == true

    buildTypes {
        getByName("debug") {
            isDebuggable = true
        }
        getByName("release") {
            isMinifyEnabled = !disableMinify
            isShrinkResources = !disableMinify
            if (!disableMinify) {
                proguardFiles(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro",
                )
            }
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets.getByName("main").assets.directories.add(generatedLegalAssets.get().asFile.absolutePath)

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

tasks.named("preBuild").configure {
    dependsOn(copyLegalDocuments)
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    val composeBom = platform("androidx.compose:compose-bom:2026.02.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("com.github.rikkahub:hugeicons-compose:1.5")
    implementation("com.mikepenz:aboutlibraries-compose-m3:14.1.0")

    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.work:work-runtime-ktx:2.10.5")

    // Real Nuvio frosted liquid-glass backdrop blur
    implementation("dev.chrisbanes.haze:haze:1.7.3")

    // Image loading (cached thumbnails)
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")

    // Media3 ExoPlayer (DASH + adaptive video+audio merging up to 4K + OkHttp HTTP/2 pool + background session)
    implementation("androidx.media3:media3-exoplayer:1.9.2")
    implementation("androidx.media3:media3-exoplayer-hls:1.9.2")
    implementation("androidx.media3:media3-exoplayer-dash:1.9.2")
    implementation("androidx.media3:media3-datasource-okhttp:1.9.2")
    implementation("androidx.media3:media3-session:1.9.2")
    implementation("androidx.media3:media3-ui:1.9.2")

    // On-device YouTube extraction (zero server/Docker/cookies)
    implementation("com.github.libre-tube:NewPipeExtractor:894ae97")
    implementation("com.squareup.okhttp3:okhttp:5.3.2")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")

    implementation("io.github.jan-tennert.supabase:auth-kt:3.4.1")
    implementation("io.github.jan-tennert.supabase:postgrest-kt:3.4.1")
    implementation("io.github.jan-tennert.supabase:realtime-kt:3.4.1")
    implementation("io.ktor:ktor-client-okhttp:3.4.1")
    implementation("io.ktor:ktor-client-websockets:3.4.1")

    // Crash & error monitoring (explicitly initialized in NuvioYTApp with PII disabled)
    implementation("io.sentry:sentry-android:8.69.0")

    testImplementation("junit:junit:4.13.2")
}
