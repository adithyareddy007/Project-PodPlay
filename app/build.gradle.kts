plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

val releaseKeystore = providers.environmentVariable("PODPLAY_KEYSTORE_FILE")

android {
    namespace = "com.podplay.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.podplay.app"
        minSdk = 26
        targetSdk = 37
        versionCode = providers.gradleProperty("podplayVersionCode").map(String::toInt).orElse(1).get()
        versionName = providers.gradleProperty("podplayVersionName").orElse("0.1.0-alpha").get()
    }

    if (releaseKeystore.isPresent) {
        signingConfigs.create("distribution") {
            storeFile = file(releaseKeystore.get())
            storePassword = providers.environmentVariable("PODPLAY_KEYSTORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("PODPLAY_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("PODPLAY_KEY_PASSWORD").get()
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("distribution")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging.resources.excludes += "META-INF/services/javax.script.ScriptEngineFactory"
}

dependencies {
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("androidx.fragment:fragment:1.8.9")
    implementation("androidx.media3:media3-cast:1.11.0")
    implementation("androidx.room:room-runtime:2.8.4")
    annotationProcessor("androidx.room:room-compiler:2.8.4")
    implementation("androidx.mediarouter:mediarouter:1.8.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.datasource.okhttp)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.okhttp)
    implementation(libs.newpipe.extractor)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)

    testImplementation(libs.junit4)
    testImplementation(libs.json)
}
