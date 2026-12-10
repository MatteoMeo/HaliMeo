pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral(); maven(url = "https://jitpack.io") }
}
rootProject.name = "HaliMeo"
include(":app", ":baselineprofile", ":core:motion", ":core:visualtokens", ":core:platform", ":core:model", ":core:network", ":core:data", ":core:designsystem", ":feature:trips", ":feature:diary", ":feature:auth", ":feature:settings", ":feature:update")
