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
        // Kakao SDK
        maven { url = uri("https://devrepo.kakao.com/nexus/content/groups/public/") }
        // jitpack — transitive 의존
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "smit_android"
include(":app")
