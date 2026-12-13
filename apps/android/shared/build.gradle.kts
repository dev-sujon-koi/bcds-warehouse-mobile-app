// The app itself, shared by Android and iOS: dependency graph, theme root
// and navigation. :app wraps it in an Activity; iosApp/ embeds the
// "Shared" framework built from it.
plugins {
    alias(libs.plugins.bcds.kmp.android.library)
    alias(libs.plugins.bcds.kmp.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:data"))
            api(project(":core:designsystem"))
            api(project(":scanner:api"))
            implementation(project(":core:model"))
            implementation(project(":scanner:mock"))
            implementation(project(":feature:auth"))
            implementation(project(":feature:home"))
            implementation(project(":feature:scannerdebug"))
            implementation(project(":feature:floor"))
            implementation(project(":feature:shops"))
            implementation(libs.jb.navigation.compose)
            implementation(libs.jb.lifecycle.runtime.compose)
            implementation(libs.jb.lifecycle.viewmodel.compose)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
