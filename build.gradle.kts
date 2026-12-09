import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

// Supported range: Paper/Folia 1.21.11 up to 26.3.
// The release jar is compiled against the oldest supported API (1.21.11) so the same jar keeps
// working across the whole range. To check that nothing used here was removed/changed in the newest
// supported API, compile against it with: ./gradlew build -PpaperApi=26.3.build.273-stable
val paperApi = providers.gradleProperty("paperApi").getOrElse("1.21.11-R0.1-SNAPSHOT")

// Minecraft version for runServer/runFolia, e.g. ./gradlew runFolia -PtestVersion=26.3
val testVersion = providers.gradleProperty("testVersion").getOrElse("1.21.11")

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApi")
}

java {
    // Java 21 bytecode runs fine on newer JVMs (Paper 26.x requires the server itself to run on
    // Java 25, but that doesn't require the plugin to be compiled with a newer --release).
    // The 26.x API artifacts are published for Java 25 only, so the -PpaperApi=26.x check needs it.
    toolchain.languageVersion = JavaLanguageVersion.of(if (paperApi.startsWith("1.")) 21 else 25)
}

// Adds a runFolia task next to runServer (both start a local test server with this plugin installed).
runPaper.folia.registerTask()

tasks {
    // Configures both runServer and runFolia.
    withType<RunServer>().configureEach {
        minecraftVersion(testVersion)
        // Paper/Folia 26.x refuse to start on anything older than Java 25.
        if (!testVersion.startsWith("1.")) {
            javaLauncher = project.javaToolchains.launcherFor {
                languageVersion = JavaLanguageVersion.of(25)
            }
        }
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version)
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
