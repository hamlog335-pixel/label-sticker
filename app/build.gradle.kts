plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.labelsticker.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.labelsticker.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 89
        versionName = "0.10"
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
    }
}

dependencies {
    // BIXOLON Android SDK and its common library
    implementation(files("libs/BixolonLabelPrinterLibrary_V2.1.3.jar"))
    implementation(files("libs/libcommon_V1.4.6.jar"))
    implementation(files("libs/Bixolon_pdf.aar"))

    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
