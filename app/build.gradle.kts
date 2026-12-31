plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.imtrinity94.hingetimes"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.imtrinity94.hingetimes"
        minSdk = 26
        targetSdk = 36
        versionCode = 32
        versionName = "0.17.2"
    }

    // One fixed key for every build, so a new APK installs over the previous one.
    // CI-generated debug keys change on every run, and Android refuses updates signed with a different key.
    // This key is only for installing the APK directly from GitHub; use a private key for a store release.
    signingConfigs {
        create("sideload") {
            storeFile = rootProject.file("signing/sideload.keystore")
            storePassword = "hingetimes"
            keyAlias = "hingetimes"
            keyPassword = "hingetimes"
        }
        // Google Play upload key. Private: it comes from GitHub secrets (see docs/play-store/PUBLISHING.md),
        // never from the repo. Used only when the build is run with -Pplay=true.
        val uploadStore = System.getenv("UPLOAD_KEYSTORE_PATH")
        if (uploadStore != null && file(uploadStore).exists()) {
            create("upload") {
                storeFile = file(uploadStore)
                storePassword = System.getenv("UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("sideload")
        }
        release {
            isMinifyEnabled = false
            // -Pplay=true: the App Bundle for Google Play, signed with the private upload key.
            // Otherwise: the APK for direct installs, signed with the shared sideload key.
            val forPlay = project.hasProperty("play") && signingConfigs.findByName("upload") != null
            signingConfig = signingConfigs.getByName(if (forPlay) "upload" else "sideload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware"); it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2"); it.testLogging.showStandardStreams = true; it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; it.maxHeapSize = "3g" } } }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.window:window:1.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jsoup:jsoup:1.18.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
