plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ua.kpi.geothermal.pz27"
    compileSdk = 35
    defaultConfig {
        applicationId = "ua.kpi.geothermal.pz27"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    flavorDimensions += "env"
    productFlavors {
        create("demo") {
            dimension = "env"
            applicationIdSuffix = ".demo"
            buildConfigField("String", "ENV_LABEL", "\"DEMO\"")
        }
        create("prod") {
            dimension = "env"
            buildConfigField("String", "ENV_LABEL", "\"PRODUCTION\"")
        }
    }

    signingConfigs {
        create("release") {
            val ks = file("pz27_release.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = "geopass2026"
                keyAlias = "geo_release"
                keyPassword = "geopass2026"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    testImplementation("junit:junit:4.13.2")
}
