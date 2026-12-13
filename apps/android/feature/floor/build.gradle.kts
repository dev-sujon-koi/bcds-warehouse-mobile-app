plugins {
    alias(libs.plugins.bcds.kmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:data"))
        }
    }
}
