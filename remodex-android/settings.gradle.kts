pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://oss.sonatype.org/content/repositories/snapshots/") }
    }
}

rootProject.name = "Remodex"
include(":app")
include(":core-model")
include(":core-crypto")
include(":core-network")
include(":core-database")
include(":core-notifications")
include(":core-billing")
include(":core-ui")
include(":domain")
include(":data-auth")
include(":data-billing")
include(":data-session")
include(":data-storage")
include(":data-git")
include(":feature-pairing")
include(":feature-timeline")
include(":feature-settings")
include(":feature-billing")
include(":feature-security")
