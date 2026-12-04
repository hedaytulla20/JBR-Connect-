plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

/**
 * Firebase configuration strategy
 * --------------------------------
 * The real google-services.json for the JBR GLOBAL Firebase project is never committed.
 * - CI injects it from the GOOGLE_SERVICES_JSON repository secret.
 * - Locally you drop the real file into app/google-services.json.
 * - If it is missing, a clearly-labelled template is copied in so the project still
 *   compiles; the app then shows a "Firebase not connected" setup screen instead of
 *   pretending to be live.
 */
val googleServices = file("google-services.json")
if (!googleServices.exists()) {
    val template = file("google-services.template.json")
    if (template.exists()) {
        template.copyTo(googleServices)
        logger.lifecycle("[JBR] app/google-services.json missing - using placeholder template. Real Firebase data will NOT load.")
    }
}
val usingPlaceholderConfig = !googleServices.exists() ||
        googleServices.readText().contains("\"jbr-global-placeholder\"")

fun buildValue(name: String, fallback: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: fallback

val deepLinkHost = buildValue("DEEP_LINK_HOST", "jbrglobal.web.app")

android {
    namespace = "com.jbrglobal.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.jbrglobal.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        vectorDrawables { useSupportLibrary = true }

        buildConfigField("boolean", "FIREBASE_PLACEHOLDER", usingPlaceholderConfig.toString())
        buildConfigField("String", "RAZORPAY_KEY_ID", "\"${buildValue("RAZORPAY_KEY_ID", "")}\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${buildValue("GOOGLE_WEB_CLIENT_ID", "")}\"")
        buildConfigField("String", "DEEP_LINK_HOST", "\"$deepLinkHost\"")
        manifestPlaceholders["deepLinkHost"] = deepLinkHost
    }

    signingConfigs {
        create("release") {
            val path = System.getenv("KEYSTORE_FILE") ?: (project.findProperty("KEYSTORE_FILE") as String?)
            if (!path.isNullOrBlank() && file(path).exists()) {
                storeFile = file(path)
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: (project.findProperty("KEYSTORE_PASSWORD") as String?)
                keyAlias = System.getenv("KEY_ALIAS") ?: (project.findProperty("KEY_ALIAS") as String?)
                keyPassword = System.getenv("KEY_PASSWORD") ?: (project.findProperty("KEY_PASSWORD") as String?)
            }
        }
    }

    buildTypes {
        debug {
            // Same applicationId as release so one google-services.json entry works for both.
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val keystoreReady = System.getenv("KEYSTORE_FILE")?.let { file(it).exists() } == true
            signingConfig = if (keystoreReady) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/DEPENDENCIES")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.google.firebase:firebase-functions-ktx")

    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    implementation("io.coil-kt:coil-compose:2.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
