plugins { id("com.android.application") }

val uploadStoreFile = providers.environmentVariable("OBD_UPLOAD_STORE_FILE").orNull
val uploadStorePassword = providers.environmentVariable("OBD_UPLOAD_STORE_PASSWORD").orNull
val uploadKeyAlias = providers.environmentVariable("OBD_UPLOAD_KEY_ALIAS").orNull
val uploadKeyPassword = providers.environmentVariable("OBD_UPLOAD_KEY_PASSWORD").orNull
val hasUploadSigning = listOf(uploadStoreFile, uploadStorePassword, uploadKeyAlias, uploadKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "com.example.oratelemetry"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.siwanonts.obdmonitor"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "1.0.0"
    }
    signingConfigs {
        if (hasUploadSigning) create("upload") {
            storeFile = file(uploadStoreFile!!)
            storePassword = uploadStorePassword
            keyAlias = uploadKeyAlias
            keyPassword = uploadKeyPassword
        }
    }
    buildTypes {
        getByName("release") {
            if (hasUploadSigning) signingConfig = signingConfigs.getByName("upload")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
