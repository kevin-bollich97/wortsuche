plugins {
    alias(libs.plugins.android.application)
}

// Versionsnummern kommen beim Release aus der GitHub Action (Tag → versionName, Lauf-Nr. → versionCode).
val appVersionName = providers.gradleProperty("appVersionName").getOrElse("1.0")
val appVersionCode = providers.gradleProperty("appVersionCode").getOrElse("1").toInt()

// Release-Signatur nur, wenn die Umgebungsvariablen gesetzt sind (GitHub Action). Der Schlüssel liegt nie im Repo.
val signingKeystore = providers.environmentVariable("SIGNING_KEYSTORE_PATH").orNull

android {
    namespace = "de.bollich.wortsuche"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "de.bollich.wortsuche"
        minSdk = 33
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signingKeystore != null) {
            create("release") {
                storeFile = file(signingKeystore)
                storeType = "PKCS12"
                storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            if (signingKeystore != null) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}