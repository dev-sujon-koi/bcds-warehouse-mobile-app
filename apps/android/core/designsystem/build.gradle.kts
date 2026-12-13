plugins {
    alias(libs.plugins.bcds.kmp.android.library)
    alias(libs.plugins.bcds.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
        }
    }
}
