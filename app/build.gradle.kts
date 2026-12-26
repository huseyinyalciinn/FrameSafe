import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

fun signingProp(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

val releaseStoreFilePath = signingProp("storeFile", "FRAMESAFE_STORE_FILE")
val releaseStorePassword = signingProp("storePassword", "FRAMESAFE_STORE_PASSWORD")
val releaseKeyAlias = signingProp("keyAlias", "FRAMESAFE_KEY_ALIAS")
val releaseKeyPassword = signingProp("keyPassword", "FRAMESAFE_KEY_PASSWORD")
val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    rootProject.file(releaseStoreFilePath).exists()
val allowClosedTestPreview =
    project.findProperty("allowClosedTestPreview")?.toString()?.toBooleanStrictOrNull() ?: true

// PostHog config: environment variable, then app/.env, then app/gradle.properties.
val dotEnvProps = Properties().apply {
    val dotEnvFile = file(".env")
    if (dotEnvFile.exists()) {
        dotEnvFile.inputStream().use { load(it) }
    }
}

fun posthogProp(key: String): String =
    listOf(System.getenv(key), dotEnvProps.getProperty(key), project.findProperty(key)?.toString())
        .firstNotNullOfOrNull { it?.trim()?.removeSurrounding("\"")?.takeIf(String::isNotBlank) }
        .orEmpty()

android {
    namespace = "com.huseyindev.framesafe"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.huseyindev.framesafe"
        minSdk = 26
        targetSdk = 36
        versionCode = 13
        versionName = "0.8.0"

        buildConfigField("boolean", "ALLOW_CLOSED_TEST_PREVIEW", allowClosedTestPreview.toString())
        buildConfigField("String", "POSTHOG_PROJECT_TOKEN", "\"${posthogProp("POSTHOG_PROJECT_TOKEN")}\"")
        buildConfigField("String", "POSTHOG_HOST", "\"${posthogProp("POSTHOG_HOST")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        localeFilters += listOf("en", "tr", "in", "pt-rBR", "es")
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            isDefault = true
        }
        create("beastHelper") {
            dimension = "distribution"
            applicationIdSuffix = ".beasthelper"
            versionNameSuffix = "-beast"
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion")
    }

    packaging {
        jniLibs {
            excludes += listOf("**/x86/**")
        }
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.version",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "**/*.kotlin_builtins"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

composeCompiler {
    includeSourceInformation.set(false)
    includeTraceMarkers.set(false)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.billing.ktx)
    implementation("com.posthog:posthog-android:4.+")

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Convenience aggregate tasks preserving standard Gradle invocations across both flavors
tasks.register("testDebugUnitTest") {
    dependsOn("testPlayDebugUnitTest", "testBeastHelperDebugUnitTest")
}
tasks.register("testReleaseUnitTest") {
    dependsOn("testPlayReleaseUnitTest", "testBeastHelperReleaseUnitTest")
}
tasks.register("lintDebug") {
    dependsOn("lintPlayDebug", "lintBeastHelperDebug")
}
tasks.register("lintRelease") {
    dependsOn("lintPlayRelease", "lintBeastHelperRelease")
}

// C1 Play Store Isolation Binary Audit Gate for app-play-release.aab
tasks.register("verifyPlayReleaseC1Isolation") {
    group = "verification"
    description = "Verifies Play Store release AAB contains 0 privileged Beast Mode strings/assets and stays under 4.0 MiB."
    dependsOn("bundlePlayRelease")

    doLast {
        val aabFile = layout.buildDirectory.file("outputs/bundle/playRelease/app-play-release.aab").get().asFile
        require(aabFile.exists()) { "Expected Play release AAB not found: ${aabFile.absolutePath}" }

        // v0.5.0 includes official Google Play Billing v7 SDK (+0.57 MiB); 4.0 MiB hard ceiling.
        val maxBytes = (4.0 * 1024 * 1024).toLong()
        require(aabFile.length() <= maxBytes) {
            "Play release AAB exceeds 4.0 MiB gate: ${aabFile.length()} bytes"
        }

        val forbiddenTokens = listOf(
            "pm disable-user",
            "disable-user",
            "device_config",
            "devicesecurity",
            "game.gos",
            "smartfpsadjuster",
            "verifier_timeout",
            "am kill-all",
            "rikka.shizuku",
            "beast_rules_v1.json"
        )

        val violations = mutableListOf<String>()
        ZipFile(aabFile).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                if (entry.name.endsWith("beast_rules_v1.json", ignoreCase = true)) {
                    violations += "Forbidden asset entry: ${entry.name}"
                    continue
                }
                if (entry.name.startsWith("BUNDLE-METADATA/")) continue
                val text = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.ISO_8859_1) }
                for (token in forbiddenTokens) {
                    if (text.contains(token, ignoreCase = true)) {
                        violations += "Entry ${entry.name} contains forbidden token '$token'"
                    }
                }
            }
        }

        require(violations.isEmpty()) {
            "C1 Play Store isolation FAILED:\n${violations.joinToString("\n")}"
        }
        val mib = aabFile.length().toDouble() / (1024.0 * 1024.0)
        logger.lifecycle(String.format("C1 Play Store isolation PASSED: %.3f MiB (%d bytes), 0 forbidden tokens.", mib, aabFile.length()))
    }
}
