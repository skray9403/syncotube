plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.skray9403.pearmotiondemo"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "com.skray9403.pearmotiondemo"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.activity)
    implementation(libs.androidx.core.ktx)
    implementation(libs.foundation)
    implementation(libs.material3)
    implementation(libs.ui)
    implementation(libs.ui.tooling.preview)
    implementation("org.jetbrains.compose.animation:animation:1.13.0-rc01")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    debugImplementation(libs.ui.tooling)
}
