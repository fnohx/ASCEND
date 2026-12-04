pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

try {
    val processEnvironmentClass = Class.forName("java.lang.ProcessEnvironment")
    
    val theEnvironmentField = processEnvironmentClass.getDeclaredField("theEnvironment")
    theEnvironmentField.isAccessible = true
    val env = theEnvironmentField.get(null) as MutableMap<String, String>
    env.remove("ANDROID_PREFS_ROOT")
    
    val theCaseInsensitiveEnvironmentField = processEnvironmentClass.getDeclaredField("theCaseInsensitiveEnvironment")
    theCaseInsensitiveEnvironmentField.isAccessible = true
    val cienv = theCaseInsensitiveEnvironmentField.get(null) as MutableMap<String, String>
    cienv.remove("ANDROID_PREFS_ROOT")
} catch (e: Exception) {
    println("Failed to hack env vars: " + e.message)
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "ASCEND"
include(":app")