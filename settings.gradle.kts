pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    // PREFER_SETTINGS: the Kotlin iPhone tooling adds its own download location while it sets up.
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "RosebankGospelHallApp"
include(":app")
include(":shared")
