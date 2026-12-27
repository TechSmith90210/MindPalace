import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("kotlin-kapt") // For Hilt
    id("com.google.devtools.ksp") version "2.1.20-1.0.32"
    id("com.google.dagger.hilt.android") // Hilt plugin
    kotlin("plugin.serialization") version "2.1.20"
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

android {
    namespace = "com.mindpalace.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mindpalace.app"
        minSdk = 31
        targetSdk = 35
        versionCode = 2
        versionName = "2.2.0"

        //google client id
        val googleClientId = localProperties.getProperty("GOOGLE_CLIENT_ID")
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"$googleClientId\"")

        //supabase client keys
        val supabaseUrl = localProperties.getProperty("SUPABASE_URL") ?: ""
        val supabaseKey = localProperties.getProperty("SUPABASE_KEY") ?: ""
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$supabaseKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Without these the app builds but cannot reach Supabase, so fail early instead.
val missingConfig = listOf("SUPABASE_URL", "SUPABASE_KEY")
    .filter { localProperties.getProperty(it).isNullOrBlank() }

tasks.matching { it.name == "preBuild" }.configureEach {
    val missing = missingConfig
    doFirst {
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Missing in local.properties: ${missing.joinToString()}. See AGENTS.md."
            )
        }
    }
}

dependencies {

    implementation(libs.androidx.core.splashscreen)

    // Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.material)


    // Compose Navigation
    implementation(libs.navigation.compose)

    // Accompanist
    implementation(libs.accompanist.navigation.material)
    implementation("com.google.accompanist:accompanist-navigation-animation:0.34.0")
    // Coil
    implementation(libs.coil.compose) // or latest
    implementation(libs.coil.gif)
    implementation(libs.coil.svg)

    // Room with KSP
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    //supabase
    implementation(platform("io.github.jan-tennert.supabase:bom:3.1.4"))
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:auth-kt")
    implementation("io.ktor:ktor-client-android:3.1.2")
    implementation("io.ktor:ktor-client-content-negotiation:3.1.2")
    implementation("io.ktor:ktor-client-cio:3.1.2")   // CIO engine for HTTP requests
    implementation("io.ktor:ktor-client-content-negotiation:3.1.2") // For JSON serialization
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.1.2") // For JSON parsing

    //google auth with supabase
    implementation ("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation ("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    implementation("org.jetbrains:markdown:0.7.3")
    implementation("com.mohamedrejeb.richeditor:richeditor-compose:1.0.0-rc11")
    implementation(libs.ksoup.entities) // decodes the text the rich editor stores
}
