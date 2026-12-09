plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "org.xiaoyekotlin.camptest"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.xiaoyekotlin.camptest"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
