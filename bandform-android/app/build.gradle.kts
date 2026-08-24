plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.apollographql.apollo").version("4.4.3")
}

android {
    namespace = "xyz.wmmp.bandform_android"
    // Compile against the installed platform (android-36). The scaffold originally
    // targeted the 36.1 minor release, which isn't installed in the CLI SDK here.
    compileSdk = 36

    defaultConfig {
        applicationId = "xyz.wmmp.bandform_android"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Default backend origin (the dev PC on the LAN). Overridable at runtime
        // from the in-app server-URL field (see ServerConfig / DataStore), so the
        // LAN IP can change without a rebuild.
        buildConfigField("String", "BF_API_ORIGIN", "\"http://192.168.1.207:8080\"")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-text-google-fonts")
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation("com.apollographql.apollo:apollo-runtime:4.4.3")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}

apollo{
    service("serviceName"){
        packageName.set("xyz.wmmp.bandform")
        schemaFile.set(file("src/main/graphql/schema.graphqls"))
    }
}