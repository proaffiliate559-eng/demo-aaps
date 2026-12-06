import java.util.Properties

// AGP 9 compiles Kotlin itself (built-in Kotlin), so only the Compose compiler plugin is applied.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing comes from keystore.properties (git-ignored). Without it, release builds
// fall back to the debug key so `./gradlew assembleRelease` still works on any machine.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
val hasUploadKey = keystoreFile.exists()

// AdMob IDs come from admob.properties (see admob.properties.example; safe to commit).
// Without it, Google's sample IDs are used, which only ever show test ads.
// Debug builds always use the test banner unit, so you never click your own live ads.
val admobFile = rootProject.file("admob.properties")
val admob = Properties().apply { if (admobFile.exists()) admobFile.inputStream().use { load(it) } }
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"
val admobAppId: String = admob.getProperty("appId") ?: testAppId
val admobBannerId: String = admob.getProperty("bannerId") ?: testBannerId
val admobRewardedId: String = admob.getProperty("rewardedId") ?: testRewardedId
for (key in listOf("appId", "bannerId", "rewardedId")) {
    if (admob.getProperty(key) == null) logger.warn("admob.properties has no $key: release builds use Google's test ID for it.")
}

android {
    namespace = "com.arrowlock.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.arrowlock.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["admobAppId"] = admobAppId
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$testBannerId\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$testRewardedId\"")
        }
        release {
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$admobBannerId\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$admobRewardedId\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (hasUploadKey) "upload" else "debug")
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
        unitTests {
            isIncludeAndroidResources = true
            all { it.maxHeapSize = "2g" }
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
}
