plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.watrooshkadev.musichub"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.watrooshkadev.musichub"
        minSdk = 28
        targetSdk = 36
        resValue("string", "soundcloud_origin", providers.gradleProperty("soundcloudOrigin").orElse("").get())
        versionCode = 7
        versionName = "0.4.0"
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":core:player"))
    implementation(project(":integrations:youtube"))
    implementation(project(":integrations:spotify"))
    implementation(libs.ktor.serialization.json)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.exoplayer)
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation(libs.coil.compose)
    debugImplementation("androidx.compose.ui:ui-tooling")
}
