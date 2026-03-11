import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

android {
    namespace = "com.neopulsar.pic2pdf"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.neopulsar.pic2pdf"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Default Test IDs (used for debug or if not overridden)
        buildConfigField("String", "PRO_PRODUCT_ID", "\"android.test.purchased\"")
        buildConfigField("String", "BANNER_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/6300978111\"")
        buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
        manifestPlaceholders["adMobAppId"] = "ca-app-pub-3940256099942544~3347511713"
    }

    signingConfigs {
        create("release") {
            storeFile = file(localProperties.getProperty("storeFile") ?: "keystore.jks")
            storePassword = localProperties.getProperty("storePassword") ?: ""
            keyAlias = localProperties.getProperty("keyAlias") ?: ""
            keyPassword = localProperties.getProperty("keyPassword") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")

            // Override with real IDs from local.properties if available
            val prodProId = localProperties.getProperty("PRO_PRODUCT_ID") ?: "android.test.purchased"
            val prodBannerId = localProperties.getProperty("BANNER_AD_UNIT_ID") ?: "ca-app-pub-3940256099942544/6300978111"
            val prodRewardedId = localProperties.getProperty("REWARDED_AD_UNIT_ID") ?: "ca-app-pub-3940256099942544/5224354917"
            val prodAdMobAppId = localProperties.getProperty("ADMOB_APP_ID") ?: "ca-app-pub-3940256099942544~3347511713"

            buildConfigField("String", "PRO_PRODUCT_ID", "\"$prodProId\"")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$prodBannerId\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"$prodRewardedId\"")
            manifestPlaceholders["adMobAppId"] = prodAdMobAppId
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs = listOf("-XXLanguage:+PropertyParamAnnotationDefaultTargetMode")
        }
    }
    buildFeatures {
        compose = true
        android.buildFeatures.buildConfig = true
    }
}


dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.exifinterface)

    implementation(libs.androidx.datastore.preferences)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.workmanager)

    implementation(libs.play.billing.ktx)
    implementation(libs.play.services.ads)
    implementation(libs.play.services.mlkit.document.scanner)
    implementation(libs.lottie.compose)

    implementation(libs.guava)
    implementation(libs.reorderable)



    // Room (Database)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Coil (Image Loading)a
    implementation(libs.coil.compose)
    implementation("com.vanniktech:android-image-cropper:4.6.0")


    implementation("androidx.compose.material:material-icons-extended:1.7.8")


    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}