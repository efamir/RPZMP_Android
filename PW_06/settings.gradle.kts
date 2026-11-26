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

rootProject.name = "PW_06_Geothermal"

include(":pz21")
include(":pz22")
include(":pz23")
include(":pz24")
include(":pz25")
include(":pz26")
include(":pz27")
