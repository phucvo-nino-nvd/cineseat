plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.cineseat"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.cineseat"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.viewmodel.savedstate)
    implementation(libs.recyclerview)
    testImplementation(libs.junit)
}
