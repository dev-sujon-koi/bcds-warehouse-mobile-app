// Shops in the warehouse: per-shop products and scanning, the warehouse
// overview, and the summary and product reports.
plugins {
    alias(libs.plugins.bcds.kmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Scans from the hardware (or mock) scanner count against a shop's products.
            implementation(project(":scanner:api"))
            // FileExporter, which saves the PDF reports.
            implementation(project(":core:common"))
        }
    }
}
