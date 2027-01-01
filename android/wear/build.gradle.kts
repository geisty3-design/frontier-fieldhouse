plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.chadgeist.frontierfieldhouse.wear"
    compileSdk = 35

    defaultConfig {
        // Must match phone applicationId so Google Wearable Data Layer pairs automatically
        applicationId = "com.chadgeist.frontierfieldhouse"
        minSdk = 30
        targetSdk = 34
        // Distinct versionCode range (4000+) from phone (:app) per Play Store multi-APKWear rules
        versionCode = 4040
        versionName = "5.11.0"
    }

    val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: ""
    val keystoreFile = if (keystorePath.isNotBlank()) file(keystorePath) else file("../keystore/frontier-fieldhouse.jks")
    val keystorePass = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "fieldhouse2027"
    val keyAliasVal = System.getenv("ANDROID_KEY_ALIAS") ?: "fieldhousekey"

    signingConfigs {
        create("release") {
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = keystorePass
                keyAlias = keyAliasVal
                keyPassword = keystorePass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (keystoreFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose for Wear OS (Pixel Watch 4 circular AMOLED + Rotary Crown)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("androidx.wear.compose:compose-navigation:1.4.0")

    // Google Play Services Wearable Data Layer (offline Bluetooth / Wi-Fi Phone <-> Watch sync)
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Pixel Watch 4 Swipe Tile & Watch-Face Complication Data Source
    implementation("androidx.wear.tiles:tiles:1.4.0")
    implementation("androidx.wear.protolayout:protolayout:1.2.0")
    implementation("androidx.wear.protolayout:protolayout-material:1.2.0")
    implementation("androidx.wear.protolayout:protolayout-expression:1.2.0")
    implementation("com.google.guava:guava:32.1.3-android")
    implementation("androidx.wear.watchface:watchface-complications-data-source-ktx:1.2.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
