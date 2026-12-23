plugins { id("com.android.application") }

android {
    namespace = "com.endlessworld.art"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.endlessworld.art"
        minSdk = 23
        targetSdk = 35
        versionCode = 4
        versionName = "1.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
