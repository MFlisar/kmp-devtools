package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.testfixtures.ProjectBuilder
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class StagePlayPublishingDataTest {

    @Test
    fun stagesRequiredAppContactDetails() {
        val root = Files.createTempDirectory("play-publishing").toFile()
        try {
            val publishDirectory = root.resolve("publish").apply { mkdirs() }
            val metadataDirectory = root.resolve("metadata")
            publishDirectory.resolve("default-language.txt").writeText("en-US")
            publishDirectory.resolve("release-notes.txt").writeText("Release notes")
            publishDirectory.resolve("store/en-US/title.txt").apply {
                parentFile.mkdirs()
                writeText("App title")
            }
            publishDirectory.resolve("store/en-US/short-description.txt").writeText("Short")
            publishDirectory.resolve("store/en-US/full-description.txt").writeText("Full")

            val task = ProjectBuilder.builder()
                .build()
                .tasks
                .register("stagePlayPublishingData", StagePlayPublishingData::class.java)
                .get()
            task.iosEnabled.set(false)
            task.requiredFilePaths.set(emptyList())
            task.minimumImageCountsByDirectory.set(emptyMap())
            task.sourceFiles.from(publishDirectory)
            task.destinationDirectory.fileValue(metadataDirectory)
            task.publishDirectoryPath.set(publishDirectory.absolutePath)
            task.language.set("en-US")
            task.track.set("internal")
            task.contactEmail.set("contact@example.com")
            task.contactPhone.set("")
            task.contactWebsite.set("https://example.com")

            task.stage()

            assertEquals("contact@example.com", metadataDirectory.resolve("contact-email.txt").readText())
            assertEquals("", metadataDirectory.resolve("contact-phone.txt").readText())
            assertEquals("https://example.com", metadataDirectory.resolve("contact-website.txt").readText())
        } finally {
            root.deleteRecursively()
        }
    }
}
