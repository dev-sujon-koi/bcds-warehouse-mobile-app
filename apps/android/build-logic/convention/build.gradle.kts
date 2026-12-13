import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.bcds.wms.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "bcds.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "bcds.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "bcds.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("kmpLibrary") {
            id = "bcds.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpAndroidLibrary") {
            id = "bcds.kmp.android.library"
            implementationClass = "KmpAndroidLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "bcds.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("kmpFeature") {
            id = "bcds.kmp.feature"
            implementationClass = "KmpFeatureConventionPlugin"
        }
    }
}
