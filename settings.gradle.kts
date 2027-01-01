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
        if (providers.gradleProperty("soulcoldwayland").orNull == "true") {
            maven("https://packages.jetbrains.team/maven/p/ij/intellij-dependencies") {
                content { includeGroup("org.jetbrains.kotlin-desktop-toolkit") }
            }
        }
    }
}

rootProject.name = "SoulColdPlayer"
include(":app", ":design", ":subsonic", ":shared:core", ":desktop", ":desktop-design")

// The native Wayland build is opt-in (./gradlew -Psoulcoldwayland=true ...): Linux x86_64 only, and not part of the
// release.
if (providers.gradleProperty("soulcoldwayland").orNull == "true") {
    include(":wayland-probe", ":desktop-wayland")
}
