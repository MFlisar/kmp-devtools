package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.ListProperty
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
    abstract val androidEnabled: Property<Boolean>

    @get:Input
    abstract val iosEnabled: Property<Boolean>

    @get:Input
    abstract val configurationFilePath: Property<String>

    @get:Input
    abstract val requiredFilePaths: ListProperty<String>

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

    @TaskAction
    fun stage() {
        val configPath = configurationFilePath.get()
        if (!androidEnabled.get()) {
            throw GradleException("Android publishing is disabled in $configPath")
        }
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

        val publishRoot = File(publishDirectoryPath.get())
        val languageValue = language.get()
        val trackValue = track.get()
        val listings = publishRoot.resolve("store").resolve(languageValue)
        val images = publishRoot.resolve("images").resolve(languageValue)
        val releaseNotes = publishRoot.resolve("release-notes.txt")

        fileSystemOperations.sync {
            from(publishRoot.resolve("default-language.txt"))
            from(listings) {
                into("listings/$languageValue")
            }
            from(images) {
                into("listings/$languageValue/graphics")
            }
            from(releaseNotes) {
                into("release-notes/$languageValue")
                rename { "$trackValue.txt" }
            }
            into(destinationDirectory.get().asFile)
        }
    }
}
