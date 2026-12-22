plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.watchnav.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.watchnav.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "0.5.6"
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    signingConfigs {
        if (System.getenv("WATCHNAV_KEYSTORE") != null) {
            create("distribution") {
                storeFile = file(System.getenv("WATCHNAV_KEYSTORE"))
                storePassword = System.getenv("WATCHNAV_STORE_PASSWORD")
                keyAlias = System.getenv("WATCHNAV_KEY_ALIAS")
                keyPassword = System.getenv("WATCHNAV_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (System.getenv("WATCHNAV_KEYSTORE") != null) signingConfig = signingConfigs.getByName("distribution")
        }
    }
}
dependencies {
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    testImplementation("junit:junit:4.13.2")
}
