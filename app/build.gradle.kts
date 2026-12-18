plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.chevstrap.rbx"
    ndkVersion = "27.0.12077973"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.chevstrap.rbx"

        minSdk = 26
        targetSdk = 37

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        versionCode = 6
        versionName = "2.0.4"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        buildConfig = true
        prefab = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    val sourceRevision = try {
        val result = providers.exec {
            commandLine("git", "rev-parse", "HEAD")
            workingDir(rootProject.projectDir)
        }.standardOutput.asText.get().trim()
        if (result.matches(Regex("[0-9a-fA-F]{40}"))) result else ""
    } catch (_: Exception) { "" }
    defaultConfig {
        buildConfigField("String", "SOURCE_REVISION", "\"$sourceRevision\"")
    }
}

dependencies {
    implementation(files("libs/discord_partner_sdk.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    implementation(projects.gateway)
    implementation(projects.common)

    testImplementation(libs.junit)
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
