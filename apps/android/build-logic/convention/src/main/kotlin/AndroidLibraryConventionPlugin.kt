import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> {
            configureAndroidCommon(this)
        }
        addUnitTestDependencies()
    }
}

/** JUnit, Truth, coroutines-test, Turbine and Robolectric for unit tests. */
internal fun Project.addUnitTestDependencies(configuration: String = "testImplementation") {
    // Robolectric fails to open its Android SDK jars when the Maven folder path
    // contains a space (e.g. C:\Users\First Last). Set the Gradle property
    // bcds.robolectricRepoDir to a space-free folder to work around it.
    val robolectricRepo = providers.gradleProperty("bcds.robolectricRepoDir")
    tasks.withType(Test::class.java).configureEach {
        robolectricRepo.orNull?.let { systemProperty("maven.repo.local", it) }
        // Robolectric's Android 16 runtime reflects into JDK internals.
        jvmArgs("--add-opens=java.base/jdk.internal.access=ALL-UNNAMED")
    }
    dependencies {
        add(configuration, libs.lib("junit"))
        add(configuration, libs.lib("truth"))
        add(configuration, libs.lib("kotlinx-coroutines-test"))
        add(configuration, libs.lib("turbine"))
        add(configuration, libs.lib("robolectric"))
        add(configuration, libs.lib("androidx-test-core"))
        add(configuration, libs.lib("androidx-test-ext-junit"))
        add(configuration, libs.lib("androidx-test-espresso-core"))
    }
}
