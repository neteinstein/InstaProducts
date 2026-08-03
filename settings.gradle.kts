pluginManagement {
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

rootProject.name = "InstaProducts"

include(":core:common")
include(":core:designsystem")
include(":core:settings")
include(":core:instagramauth")
include(":core:history")
include(":core:permissions")
include(":core:update")
include(":feature:maps")
include(":feature:productidentification")
include(":feature:videoprocessing")
include(":feature:share")
include(":feature:settings")
include(":feature:instagramauth")
include(":feature:history")
include(":feature:permissions")
include(":app")
