// `java` alone resolves to Gradle's java extension inside a build script, which shadows
// the package name — so the type has to be imported rather than fully qualified.
import java.util.Properties

plugins {
    // No kotlin-android plugin: AGP 9 ships built-in Kotlin and conflicts if it is applied.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Guest credentials live in a gitignored file. A fresh clone builds without it —
// the guest button just isn't composed when the values are blank.
val secrets = Properties().apply {
    val f = rootProject.file("secrets.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun secret(key: String): String = secrets.getProperty(key) ?: ""

// Signing material for release builds. Same deal as secrets.properties: gitignored,
// and its absence must not break a fresh clone — see the fallback in buildTypes.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

val hasReleaseKeystore = keystoreProps.getProperty("storeFile")
    ?.let { rootProject.file(it).exists() } == true

/**
 * `-Pcloudwave.signWithDebugKey=true` signs the release build with the debug key
 * instead. Needed to update a phone that already has a debug build installed:
 * Android refuses an in-place update when the signing key changes.
 */
val signWithDebugKey =
    (project.findProperty("cloudwave.signWithDebugKey") as String?)?.toBoolean() == true

/**
 * The deployed backend. Override with `-Pcloudwave.baseUrl=http://10.0.2.2:8080/`
 * (emulator) or a LAN IP to build against a backend running on this machine.
 * The trailing slash is mandatory or Retrofit drops the last path segment.
 */
val cloudwaveBaseUrl: String = (
    (project.findProperty("cloudwave.baseUrl") as String?)?.takeIf { it.isNotBlank() }
        ?: secrets.getProperty("cloudwave.baseUrl")?.takeIf { it.isNotBlank() }
        ?: "https://cloudwave-api-h0ld-my8eer.vercel.app/"
    ).let { if (it.endsWith("/")) it else "$it/" }

android {
    namespace = "com.cloudwave.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.cloudwave.android"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"

        buildConfigField("String", "GUEST_EMAIL", "\"${secret("cloudwave.guest.email")}\"")
        buildConfigField("String", "GUEST_PASSWORD", "\"${secret("cloudwave.guest.password")}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$cloudwaveBaseUrl\"")
        }
        release {
            // Falls back to the debug key so `assembleRelease` still yields an
            // installable APK on a machine without keystore.properties.
            signingConfig = signingConfigs.getByName(
                if (hasReleaseKeystore && !signWithDebugKey) "release" else "debug",
            )
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            buildConfigField("String", "BASE_URL", "\"$cloudwaveBaseUrl\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// AGP 9: Kotlin compiler options moved out of `android {}` to the top-level `kotlin {}`.
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.datasource.okhttp)
    implementation(libs.media3.common)

    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.palette)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
