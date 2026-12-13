plugins {
    alias(libs.plugins.bcds.kmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":scanner:api"))
            // The panel drives the mock scanner's simulation controls when it is active.
            implementation(project(":scanner:mock"))
        }
    }
}
