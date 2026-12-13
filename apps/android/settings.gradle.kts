pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "bcds-wms"

include(":app")
include(":shared")
include(":core:model")
include(":core:common")
include(":core:database")
include(":core:designsystem")
include(":core:data")
include(":scanner:api")
include(":scanner:mock")
include(":feature:auth")
include(":feature:home")
include(":feature:scannerdebug")
include(":feature:floor")
include(":feature:shops")
