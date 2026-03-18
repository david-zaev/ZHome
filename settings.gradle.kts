pluginManagement {
    repositories {
        // Include Google, Maven Central and Gradle plugin portal so
        // the Android Gradle plugin and Kotlin plugin can be resolved.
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
    // Fail the build if modules declare their own repositories. All dependencies
    // should come from the repositories defined here.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack is required if you choose to pull dependencies hosted on GitHub.
        maven("https://jitpack.io")
    }
}

rootProject.name = "ZHome"
include(":app")