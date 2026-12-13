import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.bcds.android.application)
    alias(libs.plugins.bcds.android.compose)
}

// ---- Build-time configuration -------------------------------------------
// Values come from config/<env>.properties (git-ignored; copy
// config/example.properties) and can be overridden with -Pbcds.<key>=value.
// Select the environment with -Pbcds.env=dev|staging|prod (default dev).
val bcdsEnv: String = providers.gradleProperty("bcds.env").getOrElse("dev")
val envFile: Properties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("config/$bcdsEnv.properties"))
        .asText.orNull?.let { load(StringReader(it)) }
}

fun config(key: String, default: String = ""): String =
    providers.gradleProperty("bcds.$key").orNull ?: envFile.getProperty(key) ?: default

fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.bcds.wms"

    defaultConfig {
        applicationId = "com.bcds.wms"
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "APP_ENV", quoted(bcdsEnv))
        buildConfigField("String", "SUPABASE_URL", quoted(config("supabaseUrl")))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", quoted(config("supabasePublishableKey")))
        buildConfigField("String", "SCANNER", quoted(config("scanner", "auto")))
        buildConfigField("int", "SESSION_TIMEOUT_MINUTES", config("sessionTimeoutMinutes", "15"))
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            // Signed with the debug key until a release keystore is set up
            // (see docs/DEVELOPER.md, "Release builds").
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    // Screens, navigation and services are shared with iOS in :shared.
    implementation(project(":shared"))
    implementation(project(":core:common"))
    implementation(project(":core:database"))
    implementation(project(":core:data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
}
