plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.google.services)
    alias(libs.plugins.compose.compiler)
}

val revenueCatApiKey = providers.gradleProperty("REVENUECAT_API_KEY").orNull.orEmpty()
val revenueCatEntitlementId = providers.gradleProperty("REVENUECAT_ENTITLEMENT_ID").orNull ?: "Pro"
val revenueCatOfferingId = providers.gradleProperty("REVENUECAT_OFFERING_ID").orNull.orEmpty()
val sentryDsn = providers.gradleProperty("SENTRY_DSN").orNull.orEmpty()

android {
    namespace = "com.remodex"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.remodex"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        manifestPlaceholders["REVENUECAT_API_KEY"] = revenueCatApiKey
        manifestPlaceholders["REVENUECAT_ENTITLEMENT_ID"] = revenueCatEntitlementId
        manifestPlaceholders["REVENUECAT_OFFERING_ID"] = revenueCatOfferingId
        buildConfigField("String", "SENTRY_DSN", "\"${sentryDsn.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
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
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/INDEX.LIST"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/versions/*/OSGI-INF/MANIFEST.MF"
        }
    }
}

dependencies {
    implementation(project(":core-model"))
    implementation(project(":core-crypto"))
    implementation(project(":core-network"))
    implementation(project(":core-database"))
    implementation(project(":core-notifications"))
    implementation(project(":core-billing"))
    implementation(project(":core-ui"))
    implementation(project(":domain"))
    implementation(project(":data-auth"))
    implementation(project(":data-billing"))
    implementation(project(":data-session"))
    implementation(project(":data-storage"))
    implementation(project(":data-git"))
    implementation(project(":feature-pairing"))
    implementation(project(":feature-timeline"))
    implementation(project(":feature-settings"))
    implementation(project(":feature-billing"))
    implementation(project(":feature-security"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.timber)
    implementation(libs.sentry.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.firebase.analytics)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
