plugins { id("com.android.application") version "9.5.3" }

android {
    namespace = "uji"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.hilmifuadi.sobatkas.uji"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "uji-1"
    }
}

dependencies { implementation("com.squareup.okhttp3:okhttp:5.5.1") }
