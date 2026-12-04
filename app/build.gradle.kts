import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Firebase Analytics (free Spark tier) is opt-in: it only turns on when the project
// ships a real google-services.json. Without it the app still builds and the
// analytics wrapper falls back to Clarity + local event log.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

android {
    namespace = "com.ropa.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ropa.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Backend configuration comes from local.properties (git-ignored).
        // Empty values mean "run with the built-in fake backend" so the app is
        // runnable with zero paid services. See README.md.
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        fun prop(key: String): String = localProps.getProperty(key, "").trim()

        val supabaseUrl = prop("supabase.url")
        val useFake = supabaseUrl.isEmpty() || prop("supabase.useFake") == "true"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${prop("supabase.anonKey")}\"")
        buildConfigField("String", "SUPABASE_AI_PROXY_URL", "\"${prop("supabase.aiProxyUrl")}\"")
        buildConfigField("String", "CLARITY_PROJECT_ID", "\"${prop("clarity.projectId")}\"")
        buildConfigField("boolean", "ENABLE_FIREBASE", "${prop("firebase.enabled") == "true"}")
        buildConfigField("boolean", "USE_FAKE_BACKEND", "$useFake")

        manifestPlaceholders["clarityProjectId"] = ""

        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
            )
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        abortOnError = false
        checkDependencies = false
    }
}

ksp {
    // Room schema export (checked into the repo for migrations/review).
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // ---- AndroidX core ----
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.security.crypto)

    // ---- Lifecycle (MVVM) ----
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.runtime.ktx)

    // ---- Navigation ----
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)

    // ---- Room ----
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // ---- DataStore ----
    implementation(libs.datastore.preferences)

    // ---- UI ----
    implementation(libs.material)
    implementation(libs.coil)

    // ---- DI ----
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.fragment)

    // ---- Async ----
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // ---- Network (Supabase Auth + PostgREST + Storage over HTTPS) ----
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // ---- Analytics: Microsoft Clarity free tier (session replay + heatmaps) ----
    implementation(libs.clarity)
    // Firebase Analytics is compiled in but only initialised when ENABLE_FIREBASE is true
    // and a google-services.json is present (see top of file).
    if (file("google-services.json").exists()) {
        implementation(platform(libs.firebase.bom))
        implementation(libs.firebase.analytics)
    }

    // ---- Unit tests (JVM only, no emulator needed) ----
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.arch.core.testing)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)

    // ---- Instrumentation (optional, not run in CI) ----
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.espresso.core)
}
