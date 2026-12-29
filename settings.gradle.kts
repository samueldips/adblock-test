pluginManagement {
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
        // ironSource / Unity LevelPlay
        maven { url = uri("https://android-sdk.is.com/") }
        // Chartboost
        maven { url = uri("https://cbsdk.s3.amazonaws.com/packages/sdk/android/") }
    }
}

rootProject.name = "AdBlock Test"
include(":app")
