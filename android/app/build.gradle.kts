plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val appId = providers.gradleProperty("discordAppId").getOrElse("0")
val gifsUrl = providers.gradleProperty("gifsUrl").getOrElse("https://example.com/status")

android {
    namespace = "dev.blink"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.blink"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.2"
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_shared", "-DAPPLICATION_ID=$appId") } }
    }
    defaultConfig { buildConfigField("String", "GIFS", "\"$gifsUrl\"") }
    buildFeatures {
        prefab = true
        buildConfig = true
        compose = true
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(files("libs/discord_partner_sdk.aar"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}
