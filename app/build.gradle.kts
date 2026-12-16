plugins {
    id("com.android.application")
}

android {
    namespace = "com.shiati.baqiralisistani"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.shiati.baqiralisistani"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
}
// force rebuild
// force rebuild with books
