import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/** Shared build settings for every module. */
internal object BcdsBuild {
    const val COMPILE_SDK = 37

    /** Compose Multiplatform 1.13 (AndroidX Compose 1.13) needs Android 37.1 to compile against. */
    const val COMPILE_SDK_MINOR = 1
    const val TARGET_SDK = 36

    /** Android 10, the baseline for Zebra MC3300xR devices. */
    const val MIN_SDK = 29

    val JAVA_VERSION = JavaVersion.VERSION_17
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow { IllegalArgumentException("No library '$alias' in libs.versions.toml") }

/** Settings shared by application and library modules. */
internal fun configureAndroidCommon(extension: CommonExtension) {
    extension.apply {
        compileSdk {
            version = release(BcdsBuild.COMPILE_SDK) { minorApiLevel = BcdsBuild.COMPILE_SDK_MINOR }
        }
        defaultConfig.minSdk = BcdsBuild.MIN_SDK
        compileOptions.sourceCompatibility = BcdsBuild.JAVA_VERSION
        compileOptions.targetCompatibility = BcdsBuild.JAVA_VERSION
        testOptions.unitTests.isIncludeAndroidResources = true
        lint.abortOnError = true
    }
}
