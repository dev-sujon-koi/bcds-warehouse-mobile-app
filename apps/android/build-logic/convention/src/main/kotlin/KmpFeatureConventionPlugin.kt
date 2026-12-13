import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature module shared by Android and iOS: Compose Multiplatform plus the
 * design system and domain model. Features never depend on each other; the
 * app passes each route the services it needs.
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bcds.kmp.android.library")
        pluginManager.apply("bcds.kmp.compose")

        dependencies {
            add("commonMainImplementation", project(":core:model"))
            add("commonMainImplementation", project(":core:designsystem"))
            add("commonMainImplementation", libs.lib("jb-lifecycle-runtime-compose"))
            add("commonMainImplementation", libs.lib("jb-lifecycle-viewmodel-compose"))
        }
    }
}
