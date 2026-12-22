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
rootProject.name = "RattilApp"
include(":app")

// Surface the root build failure as a GitHub Actions annotation so the
// cause is visible without downloading logs.
gradle.buildFinished {
    failure?.let { error ->
        var cause: Throwable? = error
        while (cause != null) {
            val message = (cause.message ?: cause.toString())
                .replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
            println("::error::BUILD-FAILURE ${cause.javaClass.simpleName}: $message")
            cause = cause.cause
        }
    }
}
