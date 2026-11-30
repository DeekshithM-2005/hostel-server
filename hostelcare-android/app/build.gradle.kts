import java.net.InetSocketAddress
import java.net.Socket
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun propOrEnv(propKey: String, envKey: String, default: String): String {
    return (project.findProperty(propKey) as? String)
        ?: System.getenv(envKey)
        ?: default
}

android {
    namespace = "com.hostelcare"
    compileSdk = 35

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        create("release") {
            val storeFilePath = keystoreProperties.getProperty("storeFile")
                ?: System.getenv("KEYSTORE_PATH")
            if (!storeFilePath.isNullOrBlank()) {
                storeFile = file(storeFilePath)
                storePassword = keystoreProperties.getProperty("storePassword")
                    ?: System.getenv("KEYSTORE_PASSWORD")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                    ?: System.getenv("KEY_ALIAS")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                    ?: System.getenv("KEY_PASSWORD")
            }
        }
    }

    defaultConfig {
        applicationId = "com.hostelcare"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val pinnedHost = propOrEnv("PINNED_HOST", "HOSTELCARE_PINNED_HOST", "api.hostelcare.edu")
        val primaryPin = propOrEnv(
            "CERT_PIN_PRIMARY",
            "HOSTELCARE_CERT_PIN_PRIMARY",
            "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
        )
        val backupPin = propOrEnv(
            "CERT_PIN_BACKUP",
            "HOSTELCARE_CERT_PIN_BACKUP",
            "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB="
        )
        buildConfigField("String", "PINNED_HOST", "\"$pinnedHost\"")
        buildConfigField("String", "CERT_PIN_PRIMARY", "\"$primaryPin\"")
        buildConfigField("String", "CERT_PIN_BACKUP", "\"$backupPin\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseBaseUrl = propOrEnv(
                "RELEASE_BASE_URL",
                "HOSTELCARE_RELEASE_BASE_URL",
                "https://api.hostelcare.edu/api/v1/"
            )
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")

            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null && releaseSigning.storeFile!!.exists()) {
                signingConfig = releaseSigning
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            val debugBaseUrl = propOrEnv(
                "DEBUG_BASE_URL",
                "HOSTELCARE_DEBUG_BASE_URL",
                "http://10.0.2.2:3000/api/v1/"
            )
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi"
        )
    }
}

dependencies {
    // AndroidX & Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    // Jetpack Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)

    // Hilt Dependency Injection
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Networking (Retrofit + OkHttp)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)

    // Room Database
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // Image loading
    implementation(libs.coil.compose)

    // Logging
    implementation(libs.timber)

    // Firebase Cloud Messaging
    implementation(libs.firebase.messaging)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Automatically start the local backend daemon on Windows when building/running debug in Android Studio
abstract class EnsureLocalBackendTask : DefaultTask() {
    @get:Input
    abstract val enabledFlag: Property<Boolean>

    @get:Input
    abstract val scriptPath: Property<String>

    @TaskAction
    fun run() {
        if (!enabledFlag.get()) return
        val isPortListening = try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", 3000), 250)
                true
            }
        } catch (_: Exception) {
            false
        }
        if (!isPortListening) {
            logger.lifecycle("HostelCare local backend not detected on port 3000 — starting automatically...")
            val startedViaTask = try {
                val taskQuery = ProcessBuilder("schtasks.exe", "/Query", "/TN", "HostelCareBackend")
                    .redirectErrorStream(true).start()
                if (taskQuery.waitFor() == 0) {
                    val taskRun = ProcessBuilder("schtasks.exe", "/Run", "/TN", "HostelCareBackend")
                        .redirectErrorStream(true).start()
                    taskRun.waitFor() == 0
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }

            if (startedViaTask) {
                val deadline = System.currentTimeMillis() + 15_000L
                while (System.currentTimeMillis() < deadline) {
                    val ready = try {
                        Socket().use { s ->
                            s.connect(InetSocketAddress("127.0.0.1", 3000), 250)
                            true
                        }
                    } catch (_: Exception) {
                        false
                    }
                    if (ready) break
                    Thread.sleep(400)
                }
            } else {
                val process = ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-WindowStyle",
                    "Hidden",
                    "-ExecutionPolicy",
                    "Bypass",
                    "-File",
                    scriptPath.get()
                ).redirectErrorStream(true).start()
                val exitCode = process.waitFor()
                if (exitCode != 0) {
                    logger.warn("Auto-starting local backend exited with code $exitCode; continuing build.")
                }
            }
        }
    }
}

val configuredDebugBaseUrl = propOrEnv(
    "DEBUG_BASE_URL",
    "HOSTELCARE_DEBUG_BASE_URL",
    "http://10.0.2.2:3000/api/v1/"
)
val localBackendScript = rootProject.file("../hostelcare-backend/scripts/start-backend-service.ps1")
val localBackendScriptPath = localBackendScript.absolutePath
val shouldAutoStartLocalBackend =
    System.getProperty("os.name").lowercase().contains("win") &&
        System.getenv("CI") != "true" &&
        localBackendScript.exists() &&
        (configuredDebugBaseUrl.contains("10.0.2.2:3000") ||
            configuredDebugBaseUrl.contains("localhost:3000") ||
            configuredDebugBaseUrl.contains("127.0.0.1:3000"))

tasks.register<EnsureLocalBackendTask>("ensureLocalBackendRunning") {
    outputs.upToDateWhen { false }
    enabledFlag.set(shouldAutoStartLocalBackend)
    scriptPath.set(localBackendScriptPath)
}

tasks.matching { it.name == "assembleDebug" || it.name == "installDebug" }.configureEach {
    dependsOn("ensureLocalBackendRunning")
}
