plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kover)
}

// URL base de la API. Emulador Android: 10.0.2.2 apunta al localhost de tu PC.
// Para un celular físico: ./gradlew installDebug -PapiBaseUrl=http://192.168.X.X:3000/
val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?) ?: "http://10.0.2.2:3000/"

android {
    namespace = "com.gastoncesarfd.artgallery"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gastoncesarfd.artgallery"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
}

kover {
    reports {
        filters {
            excludes {
                // La UI declarativa se valida con tests instrumentados / manuales; el resto se mide.
                annotatedBy("androidx.compose.runtime.Composable")
                packages("com.gastoncesarfd.artgallery.ui.theme")
                classes(
                    "*BuildConfig",
                    "*ComposableSingletons*",
                    "*ScreenKt",
                    "*.ArtworkCardKt",
                    "*.AppNavigationKt",
                    "*.Routes",
                    "com.gastoncesarfd.artgallery.MainActivity",
                    "com.gastoncesarfd.artgallery.ArtApplication",
                    "*.R", "*.R$*"
                )
            }
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.paging.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
