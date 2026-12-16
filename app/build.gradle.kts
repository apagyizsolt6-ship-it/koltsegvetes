plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// A verziót a gradle.properties appVersion sora adja meg
val appVersion = providers.gradleProperty("appVersion").get().trim()
val (versionMajor, versionMinor, versionPatch) = appVersion.split(".").map { it.toInt() }

android {
    namespace = "hu.koltsegvetes.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "hu.koltsegvetes.app"
        minSdk = 26
        targetSdk = 35
        versionCode = versionMajor * 10_000 + versionMinor * 100 + versionPatch
        versionName = appVersion
    }

    // A kulcsot a CI adja át a GitHub Secretsből; a repóban nincs kulcs.
    val signingKeystore = System.getenv("SIGNING_KEYSTORE_FILE")
    if (signingKeystore != null) {
        signingConfigs.create("release") {
            storeFile = file(signingKeystore)
            storePassword = System.getenv("SIGNING_PASSWORD")
            keyAlias = "koltsegvetes"
            keyPassword = System.getenv("SIGNING_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Így a fejlesztői változat a kiadott app mellé települ, nem helyette
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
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
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Ujjlenyomatos zár; a biometric régi fragment verziót hozna magával
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    // Automatikus mentés a háttérben, a felhasználó által választott mappába
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.documentfile:documentfile:1.0.1")

    val lifecycleVersion = "2.8.7"
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycleVersion")

    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    testImplementation("junit:junit:4.13.2")
}
