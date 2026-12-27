plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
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
        versionName = "0.1"
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_shared", "-DAPPLICATION_ID=$appId") } }
    }
    defaultConfig { buildConfigField("String", "GIFS", "\"$gifsUrl\"") }
    buildFeatures {
        prefab = true
        buildConfig = true
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { implementation(files("libs/discord_partner_sdk.aar")) }
