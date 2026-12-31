plugins { id("com.android.application") }

android {
    namespace = "com.docvault"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.docvault.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "2.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { implementation("net.lingala.zip4j:zip4j:2.11.5") }
