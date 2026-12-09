import java.util.Properties

val appVersionName = "0.1.0-alpha.1"

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun signProp(name: String): String? = System.getenv(name) ?: keystoreProps.getProperty(name)

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.ohmymeme.app"
    compileSdk {
        version = release(36)
    }

    signingConfigs {
        create("release") {
            storeFile = signProp("KEYSTORE_PATH")?.let { rootProject.file(it) }
            storePassword = signProp("KEYSTORE_STORE_PASSWORD")
            keyAlias = signProp("KEYSTORE_KEY_ALIAS")
            keyPassword = signProp("KEYSTORE_KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "io.github.zzzsy01.memebridge"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.material)
    implementation(libs.xz)
    implementation(libs.androidx.documentfile)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.zxing.embedded)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
