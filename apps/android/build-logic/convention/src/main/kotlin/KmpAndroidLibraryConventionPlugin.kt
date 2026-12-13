import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Kotlin shared by Android and iOS that also needs Android APIs (Compose UI,
 * platform services). Android unit tests live in src/androidHostTest and run
 * on Robolectric.
 *
 * The namespace defaults to com.bcds.wms + the module path
 * (":feature:auth" -> com.bcds.wms.feature.auth).
 */
class KmpAndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")

        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
        (kotlin as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
            namespace = "com.bcds.wms" + path.replace(':', '.')
            compileSdk {
                version = release(BcdsBuild.COMPILE_SDK) { minorApiLevel = BcdsBuild.COMPILE_SDK_MINOR }
            }
            minSdk = BcdsBuild.MIN_SDK
            withHostTest { isIncludeAndroidResources = true }
            lint.abortOnError = true
        }
        kotlin.targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
        kotlin.configureIosTargets()
        addUnitTestDependencies(configuration = "androidHostTestImplementation")
    }
}
