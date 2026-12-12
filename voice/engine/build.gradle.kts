plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val voxPorcupineAccessKey: String = (project.findProperty("voxPorcupineAccessKey") as String? ?: "")

android {
    namespace = "com.voxdrive.voice.engine"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
        buildConfigField("String", "VOX_PORCUPINE_ACCESS_KEY", "\"$voxPorcupineAccessKey\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.hilt.android)
    implementation(libs.porcupine.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
}
