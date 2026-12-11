package com.michaelflisar.kmpdevtools.features.publish

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayPublishingImageRequirementsTest {

    @Test
    fun acceptsMultipleImagesWithArbitraryNames() {
        val directory = Files.createTempDirectory("play-images").toFile()
        try {
            directory.resolve("cover.png").createNewFile()
            directory.resolve("screenshot-02.jpg").createNewFile()
            directory.resolve("nested").mkdir()
            directory.resolve("nested/screenshot-03.jpeg").createNewFile()

            assertEquals(
                emptyList(),
                PlayPublishingImageRequirements.findInsufficient(
                    mapOf(directory.absolutePath to 2)
                )
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun reportsDirectoriesBelowTheirMinimumImageCount() {
        val directory = Files.createTempDirectory("play-images").toFile()
        try {
            directory.resolve("only-image.png").createNewFile()

            assertEquals(
                listOf("${directory.absolutePath} (requires at least 2 images, found 1)"),
                PlayPublishingImageRequirements.findInsufficient(
                    mapOf(directory.absolutePath to 2)
                )
            )
        } finally {
            directory.deleteRecursively()
        }
    }
}
