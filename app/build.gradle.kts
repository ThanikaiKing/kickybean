import java.net.URI
import java.util.Properties
import java.util.zip.ZipInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Release signing. Values come from keystore.properties in the project root (gitignored),
// or from KICK_* environment variables in CI. Without them, release builds are unsigned.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}
fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key) ?: providers.environmentVariable(env).orNull

android {
    namespace = "com.phoenixdev.babykickcounter"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.phoenixdev.babykickcounter"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            signingValue("storeFile", "KICK_KEYSTORE_FILE")?.let { storeFile = rootProject.file(it) }
            storePassword = signingValue("storePassword", "KICK_KEYSTORE_PASSWORD")
            keyAlias = signingValue("keyAlias", "KICK_KEY_ALIAS")
            keyPassword = signingValue("keyPassword", "KICK_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// Chillax (ITF Free Font License) may not be redistributed, so it isn't in the repository.
// Each developer downloads their own copy from Fontshare with: ./gradlew fetchFonts
val fontDir: File = layout.projectDirectory.dir("src/main/res/font").asFile
val chillax = mapOf("Chillax-Medium.ttf" to "chillax_medium.ttf", "Chillax-Semibold.ttf" to "chillax_semibold.ttf")

val fetchFonts by tasks.registering {
    group = "setup"
    description = "Downloads Chillax from Fontshare into src/main/res/font."
    doLast {
        fontDir.mkdirs()
        var lastError: Exception? = null
        repeat(3) {
            try {
                val bytes = URI("https://api.fontshare.com/v2/fonts/download/chillax").toURL().readBytes()
                val found = mutableMapOf<String, ByteArray>()
                ZipInputStream(bytes.inputStream()).use { zip ->
                    generateSequence { zip.nextEntry }.forEach { entry ->
                        val target = chillax[entry.name.substringAfterLast('/')]
                        if (target != null && target !in found) found[target] = zip.readBytes()
                    }
                }
                check(found.keys == chillax.values.toSet()) { "Fontshare archive is missing ${chillax.values - found.keys}" }
                found.forEach { (name, data) -> fontDir.resolve(name).writeBytes(data) }
                println("Chillax saved to $fontDir. Its licence (ITF FFL) forbids committing or redistributing these files.")
                return@doLast
            } catch (e: Exception) {
                lastError = e // Fontshare sometimes cuts a download short; try again.
            }
        }
        throw GradleException("Couldn't download Chillax from Fontshare", lastError)
    }
}

val checkFonts by tasks.registering {
    description = "Fails early, with instructions, when the Chillax font files are missing."
    val required = chillax.values.map { fontDir.resolve(it) }
    doLast {
        val missing = required.filterNot { it.exists() }.map { it.name }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Missing font files: $missing.\n" +
                    "Chillax isn't in the repository because its licence forbids redistribution.\n" +
                    "Run ./gradlew fetchFonts to download your own copy from Fontshare (https://www.fontshare.com/fonts/chillax).",
            )
        }
    }
}
tasks.named("preBuild") { dependsOn(checkFonts) }

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
