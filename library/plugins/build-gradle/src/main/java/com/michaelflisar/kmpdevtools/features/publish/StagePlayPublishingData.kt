package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import javax.inject.Inject

@DisableCachingByDefault(because = "Stages local Play publishing metadata.")
abstract class StagePlayPublishingData : DefaultTask() {

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @get:Input
    abstract val iosEnabled: Property<Boolean>

    @get:Input
    abstract val requiredFilePaths: ListProperty<String>

    @get:Input
    abstract val minimumImageCountsByDirectory: MapProperty<String, Int>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val destinationDirectory: DirectoryProperty

    @get:Input
    abstract val publishDirectoryPath: Property<String>

    @get:Input
    abstract val language: Property<String>

    @get:Input
    abstract val track: Property<String>

    @get:Input
    abstract val contactEmail: Property<String>

    @get:Input
    abstract val contactPhone: Property<String>

    @get:Input
    abstract val contactWebsite: Property<String>

    @TaskAction
    fun stage() {
        if (iosEnabled.get()) {
            throw GradleException("iOS publishing is not implemented.")
        }

        val missingFiles = requiredFilePaths.get()
            .map(::File)
            .filterNot(File::isFile)
        if (missingFiles.isNotEmpty()) {
            throw GradleException(
                "Play publishing files are missing:\n${missingFiles.joinToString("\n") { it.path }}"
            )
        }

        val insufficientImages = PlayPublishingImageRequirements.findInsufficient(
            minimumImageCountsByDirectory.get()
        )
        if (insufficientImages.isNotEmpty()) {
            throw GradleException(
                "Play publishing image directories do not contain enough images:\n" +
                    insufficientImages.joinToString("\n")
            )
        }

        val publishRoot = File(publishDirectoryPath.get())
        val languageValue = language.get()
        val trackValue = track.get()
        val listings = publishRoot.resolve("store").resolve(languageValue)
        val images = publishRoot.resolve("images").resolve(languageValue)
        val releaseNotes = publishRoot.resolve("release-notes.txt")
        val graphicsPath = "listings/$languageValue/graphics"
        val singleImageFiles = mapOf(
            "icon" to images.resolve("icon.png"),
            "feature-graphic" to images.resolve("feature-graphic.png"),
            "tv-banner" to images.resolve("tv-banner.png"),
        )
        val singleImageFileNames = singleImageFiles.values.map(File::getName).toSet()

        fileSystemOperations.sync {
            from(publishRoot.resolve("default-language.txt"))
            from(listings) {
                into("listings/$languageValue")
            }
            from(images) {
                eachFile {
                    if (relativePath.pathString in singleImageFileNames) {
                        exclude()
                    }
                }
                into(graphicsPath)
            }
            singleImageFiles.forEach { (mediaType, imageFile) ->
                if (imageFile.isFile) {
                    from(imageFile) {
                        into("$graphicsPath/$mediaType")
                    }
                }
            }
            from(releaseNotes) {
                into("release-notes/$languageValue")
                rename { "$trackValue.txt" }
            }
            into(destinationDirectory.get().asFile)
        }

        val destination = destinationDirectory.get().asFile
        destination.resolve("contact-email.txt").writeText(contactEmail.get())
        destination.resolve("contact-phone.txt").writeText(contactPhone.get())
        destination.resolve("contact-website.txt").writeText(contactWebsite.get())
    }
}

internal object PlayPublishingImageRequirements {

    private val supportedExtensions = setOf("png", "jpg", "jpeg")

    fun findInsufficient(requiredImageCounts: Map<String, Int>): List<String> =
        requiredImageCounts.toSortedMap().mapNotNull { (path, minimumCount) ->
            val directory = File(path)
            if (!directory.isDirectory) {
                return@mapNotNull "$path (directory is missing; requires at least $minimumCount images)"
            }

            val imageCount = directory.walkTopDown()
                .filter { it.isFile && it.extension.lowercase() in supportedExtensions }
                .count()
            if (imageCount < minimumCount) {
                "$path (requires at least $minimumCount images, found $imageCount)"
            } else {
                null
            }
        }
}
