import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Adresse du webhook Home Assistant (lampe témoin), gardée hors du dépôt : maison.webhook dans local.properties.
// -PsansMaison compile sans adresse, pour l'APK partagé dans apk/.
val maisonWebhook: String = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}.getProperty("maison.webhook", "").takeUnless { project.hasProperty("sansMaison") } ?: ""

android {
    namespace = "fr.thouv.hello"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.thouv.hello"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "MAISON_WEBHOOK", "\"$maisonWebhook\"")
    }

    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
