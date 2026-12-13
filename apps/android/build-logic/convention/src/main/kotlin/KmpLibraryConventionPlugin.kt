import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Plain Kotlin shared by Android and iOS, with no Android dependency.
 * The JVM target runs the fast unit tests and is what Android consumes.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        extensions.configure<KotlinMultiplatformExtension> {
            jvm {
                compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
            }
            configureIosTargets()
        }
        tasks.withType<Test>().configureEach { useJUnit() }
        dependencies {
            add("jvmTestImplementation", libs.lib("junit"))
            add("jvmTestImplementation", libs.lib("truth"))
            add("jvmTestImplementation", libs.lib("kotlinx-coroutines-test"))
            add("jvmTestImplementation", libs.lib("turbine"))
        }
    }
}

/** iPhone and the Apple-silicon simulator. Binaries link on macOS only. */
internal fun KotlinMultiplatformExtension.configureIosTargets() {
    iosArm64()
    iosSimulatorArm64()
}
