import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

plugins {
    id("com.android.library") version "9.1.1" apply false
    id("com.android.application") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}

val releaseVersion = "0.3.0-rc01"
val localRepository = layout.buildDirectory.dir("maven")

subprojects {
    group = "dev.miglasskit"
    version = releaseVersion

    plugins.withId("maven-publish") {
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "ProjectLocal"
                    url = localRepository.get().asFile.toURI()
                }
            }
            publications.register<MavenPublication>("release") {
                pom {
                    name.set(project.name)
                    description.set("Native same-window HyperOS glass for Android")
                }
            }
        }
        afterEvaluate {
            extensions.getByType<PublishingExtension>()
                .publications.named<MavenPublication>("release") {
                    from(components["release"])
                }
        }
    }
}

tasks.register<Zip>("bundleLocalRelease") {
    group = "distribution"
    description = "Package the local Maven repository and the sample APK."
    dependsOn(
        ":miglass-core:publishReleasePublicationToProjectLocalRepository",
        ":miglass-compose:publishReleasePublicationToProjectLocalRepository",
        ":playground:assembleDebug",
    )
    archiveBaseName.set("MiGlassKit")
    archiveVersion.set(releaseVersion)
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    from(localRepository) {
        into("maven")
        include("dev/miglasskit/**/$releaseVersion/**")
    }
    from(project(":playground").layout.buildDirectory.file("outputs/apk/debug/playground-debug.apk"))
    from("README.md", "NOTICE")
    from("research") { into("research") }
}
