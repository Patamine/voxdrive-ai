plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":core:model"))
    api(project(":ai:nlu"))
    implementation(project(":core:security"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.core)
}
