plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

// Release signing is read from environment variables only (set by CI from
// GitHub secrets). Nothing secret is ever stored in this repository.
val keystorePath: String? = System.getenv("ARC_KEYSTORE_PATH")

// Screenshot tests (Robolectric + Roborazzi) live in src/screenshotTest and are
// on by default. Pass -PnoScreenshots to run only the fast pure-JVM logic tests.
val screenshots = !providers.gradleProperty("noScreenshots").isPresent

android {
    namespace = "com.gumygam.arcabba"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gumygam.arcabba"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("ARC_VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("ARC_VERSION_NAME") ?: "1.0.0-dev"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("ARC_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ARC_KEY_ALIAS")
                keyPassword = System.getenv("ARC_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                // Opt-in tools that run as tests: -Pprobe (Sudoku stats), -PgenSudoku (regenerate the Sudoku packs).
                listOf("probe", "genSudoku").forEach { k -> if (providers.gradleProperty(k).isPresent) it.systemProperty(k, "1") }
                it.systemProperty("assetsDir", file("src/main/assets").absolutePath)
                // Optional: point at pre-downloaded android-all jars for offline/rate-limited machines.
                System.getenv("ROBOLECTRIC_DEPS_DIR")?.let { dir ->
                    it.systemProperty("robolectric.offline", "true")
                    it.systemProperty("robolectric.dependency.dir", dir)
                    it.systemProperty("robolectric.enabledSdks", "34")
                }
            }
        }
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    if (screenshots) sourceSets.getByName("test").java.srcDir("src/screenshotTest/java")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlin:kotlin-reflect:2.0.21")
    if (screenshots) {
        testImplementation(libs.robolectric)
        testImplementation(platform(libs.compose.bom))
        testImplementation(libs.compose.ui.test.junit4)
        testImplementation(libs.roborazzi)
        testImplementation(libs.roborazzi.compose)
        testImplementation(libs.roborazzi.junit.rule)
    }
}
