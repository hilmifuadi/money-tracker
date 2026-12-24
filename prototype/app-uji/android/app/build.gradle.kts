plugins { id("com.android.application") version "9.5.3" }

android {
    namespace = "uji"
    compileSdk = 37
    buildFeatures { buildConfig = true }
    defaultConfig {
        applicationId = "io.github.hilmifuadi.sobatkas.uji"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "uji-1"
        // Berisi kode rahasia, jadi datang dari secret GitHub dan tidak pernah ditulis di repo.
        buildConfigField("String", "ALAMAT", "\"${providers.environmentVariable("ALAMAT_UJI").getOrElse("")}\"")
    }
}

dependencies { implementation("com.squareup.okhttp3:okhttp:5.5.1") }
