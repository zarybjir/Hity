plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val env: Map<String, String> = System.getenv()

android {
    namespace = "cz.hity.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "cz.hity.app"
        minSdk = 28
        targetSdk = 34
        versionCode = (env["GITHUB_RUN_NUMBER"] ?: "1").toInt()
        versionName = env["GITHUB_RUN_NUMBER"] ?: "1"
        buildConfigField("String", "REPO", "\"${env["GITHUB_REPOSITORY"] ?: ""}\"")
        buildConfigField("String", "APK_NAME", "\"hity.apk\"")
        resValue("string", "app_name", "Hity")
        resValue("color", "brand", "#1b1f3b")
    }
    buildFeatures { buildConfig = true }
    // Samostatná zkušební instalace vedle vydané aplikace.
    if (providers.gradleProperty("hityPreview").orNull == "true") {
        buildTypes.getByName("debug") {
            applicationIdSuffix = ".preview"
            resValue("string", "app_name", "Hity Náhled")
            buildConfigField("String", "REPO", "\"\"")
        }
    }
    val keystore = env["KEYSTORE_FILE"]
    if (keystore != null) {
        signingConfigs {
            create("release") {
                storeFile = file(keystore)
                storePassword = env["KEYSTORE_PASSWORD"]
                keyAlias = "hity"
                keyPassword = env["KEYSTORE_PASSWORD"]
            }
        }
        buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("release") } }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}


dependencies {
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    testImplementation("junit:junit:4.13.2")
}
