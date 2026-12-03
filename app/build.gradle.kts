plugins { id("com.android.application") }

android {
    namespace = "com.example.oratelemetry"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.oratelemetry"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "0.6.1"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
