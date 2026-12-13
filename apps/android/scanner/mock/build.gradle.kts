plugins {
    alias(libs.plugins.bcds.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":scanner:api"))
            implementation(libs.kotlinx.atomicfu)
        }
    }
}
