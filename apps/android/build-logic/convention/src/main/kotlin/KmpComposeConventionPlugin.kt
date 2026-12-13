import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Adds Compose Multiplatform to a bcds.kmp.android.library module, so its
 * screens compile for both Android and iOS.
 */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        dependencies {
            add("commonMainImplementation", libs.lib("compose-mp-runtime"))
            add("commonMainImplementation", libs.lib("compose-mp-foundation"))
            add("commonMainImplementation", libs.lib("compose-mp-ui"))
            add("commonMainImplementation", libs.lib("compose-mp-material3"))
            add("commonMainImplementation", libs.lib("compose-mp-material-icons-extended"))
            add("commonMainImplementation", libs.lib("compose-mp-ui-tooling-preview"))

            // Robolectric UI tests use the AndroidX test APIs directly.
            val bom = platform(libs.lib("androidx-compose-bom"))
            add("androidHostTestImplementation", bom)
            add("androidHostTestImplementation", libs.lib("androidx-compose-ui-test-junit4"))
            add("androidHostTestImplementation", libs.lib("androidx-compose-ui-test-manifest"))
        }
    }
}
