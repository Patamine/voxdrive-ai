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
rootProject.name = "VoxDriveAI"
include(":app")
include(":core:model")
include(":core:common")
include(":core:security")
include(":core:permissions")
include(":core:data")
include(":core:designsystem")
include(":voice:engine")
include(":ai:nlu")
include(":ai:conversation")
include(":feature:contacts")
include(":feature:telephony")
include(":feature:messaging")
include(":feature:device")
include(":feature:media")
include(":feature:driving")
include(":testing")
