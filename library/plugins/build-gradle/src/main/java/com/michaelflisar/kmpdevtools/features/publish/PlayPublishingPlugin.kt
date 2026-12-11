package com.michaelflisar.kmpdevtools.features.publish

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.github.triplet.gradle.play.PlayPublisherExtension
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.TaskProvider
import java.io.File
import java.util.Properties

internal object PlayPublishingPlugin {

    fun configure(project: Project, extension: PlayPublishingExtension) {
        project.pluginManager.withPlugin("com.android.application") {
            val configFile = defaultConfigFile(project)
            if (configFile.isFile && isConfiguredProject(project, configFile)) {
                project.pluginManager.apply("com.github.triplet.play")
                project.extensions
                    .getByType(ApplicationAndroidComponentsExtension::class.java)
                    .finalizeDsl { android ->
                        val settings = settingsForProject(project, extension, configFile) ?: return@finalizeDsl
                        val publishDirectory = configFile.parentFile.canonicalFile
                        val publisherKey = publishDirectory.resolve(settings.credentialsPath).canonicalFile
                        project.extensions.getByType(PlayPublisherExtension::class.java).apply {
                            serviceAccountCredentials.set(publisherKey)
                            track.set(settings.track)
                            defaultToAppBundles.set(true)
                        }
                        configureReleaseSigning(project, settings, android)
                    }
            }
            project.afterEvaluate {
                configureAndroidProject(project, extension)
            }
        }
    }

    private fun configureAndroidProject(project: Project, extension: PlayPublishingExtension) {
        val configFile = defaultConfigFile(project)
        val settings = settingsForProject(project, extension, configFile) ?: return
        val androidProjectDirectory = project.rootProject.file(settings.androidProjectPath).canonicalFile
        if (!project.plugins.hasPlugin("com.github.triplet.play")) {
            throw GradleException(
                "The Play Publisher plugin must be applied before Android variants are configured."
            )
        }

        val publishDirectory = configFile.parentFile.canonicalFile
        val stagedPlayMetadataDirectory = androidProjectDirectory
            .resolve(settings.metadataPath)
            .canonicalFile
        if (!stagedPlayMetadataDirectory.toPath().startsWith(androidProjectDirectory.toPath()) ||
            stagedPlayMetadataDirectory == androidProjectDirectory
        ) {
            throw GradleException(
                "'android.project.metadataPath' must point to a subdirectory of 'android.project.path'."
            )
        }

        val publisherKey = publishDirectory.resolve(settings.credentialsPath).canonicalFile
        if (!publisherKey.toPath().startsWith(publishDirectory.toPath())) {
            throw GradleException("'android.play.credentialsPath' must point to a file inside the publishing directory.")
        }

        val languageImages = publishDirectory.resolve("images").resolve(settings.language)
        val listingFiles = publishDirectory.resolve("store").resolve(settings.language)
        val releaseNotes = publishDirectory.resolve("release-notes.txt")
        val requiredPlayPublishingFiles = listOf(
            publishDirectory.resolve("default-language.txt"),
            releaseNotes,
            listingFiles.resolve("title.txt"),
            listingFiles.resolve("short-description.txt"),
            listingFiles.resolve("full-description.txt"),
            languageImages.resolve("icon.png"),
            languageImages.resolve("feature-graphic.png"),
        )
        val minimumPlayPublishingImageCountsByDirectory = mapOf(
            languageImages.resolve("phone-screenshots").absolutePath to 2,
        )
        val stagePlayPublishingData = project.tasks.register(
            "stagePlayPublishingData",
            StagePlayPublishingData::class.java
        ) {
            iosEnabled.set(settings.iosEnabled)
            publishDirectoryPath.set(publishDirectory.absolutePath)
            language.set(settings.language)
            track.set(settings.track)
            contactEmail.set(settings.contact)
            contactPhone.set(settings.contactPhone)
            contactWebsite.set(settings.contactWebsite)
            requiredFilePaths.set(requiredPlayPublishingFiles.map(File::getAbsolutePath))
            minimumImageCountsByDirectory.set(minimumPlayPublishingImageCountsByDirectory)
            sourceFiles.from(
                publishDirectory.resolve("default-language.txt"),
                listingFiles,
                languageImages,
                releaseNotes,
            )
            destinationDirectory.fileValue(stagedPlayMetadataDirectory)
        }

        val cleanStagedPlayPublishingData = project.tasks.register(
            "cleanStagedPlayPublishingData",
            Delete::class.java
        ) {
            delete(stagedPlayMetadataDirectory)
        }

        configurePlayPublishingTasks(
            project = project,
            stagePlayPublishingData = stagePlayPublishingData,
            cleanStagedPlayPublishingData = cleanStagedPlayPublishingData,
            publishApp = settings.publishApp,
            publishListing = settings.publishListing,
        )

    }

    private fun settingsForProject(
        project: Project,
        extension: PlayPublishingExtension,
        configFile: File,
    ): PlayPublishingSettings? {
        if (!configFile.isFile) {
            if (extension.hasOverrides()) {
                throw GradleException("Missing Play publishing configuration: ${configFile.path}")
            }
            return null
        }

        val fileSettings = PlayPublishingSettings.load(configFile)
        val settings = fileSettings.withOverrides(extension.overrides())
        val androidProjectDirectory = project.rootProject.file(settings.androidProjectPath).canonicalFile
        if (!androidProjectDirectory.isDirectory) {
            throw GradleException(
                "'android.project.path' must point to an existing Android application project."
            )
        }
        return settings.takeIf { androidProjectDirectory == project.projectDir.canonicalFile }
    }

    private fun defaultConfigFile(project: Project): File =
        project.rootProject.layout.projectDirectory.file("publish/config.properties").asFile

    private fun isConfiguredProject(project: Project, configFile: File): Boolean {
        val properties = Properties().apply {
            configFile.inputStream().use(::load)
        }
        val androidProjectPath = properties.getProperty("android.project.path")?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: throw GradleException("Missing 'android.project.path' in ${configFile.path}")
        return project.rootProject.file(androidProjectPath).canonicalFile ==
            project.projectDir.canonicalFile
    }

    private fun configureReleaseSigning(
        project: Project,
        settings: PlayPublishingSettings,
        android: ApplicationExtension,
    ) {
        val releaseSigningValues = mapOf(
            "android.release.keystoreFile" to settings.releaseStoreFile,
            "android.release.keystorePassword" to settings.releaseStorePassword,
            "android.release.keyAlias" to settings.releaseKeyAlias,
            "android.release.keyPassword" to settings.releaseKeyPassword,
        )
        val missingReleaseSigningProperties = releaseSigningValues
            .filterValues { it.isNullOrBlank() }
            .keys
        val releaseStoreFile = settings.releaseStoreFile?.let(project.rootProject::file)
        val releaseSigningConfigured =
            missingReleaseSigningProperties.isEmpty() && releaseStoreFile?.isFile == true
        val configuredReleaseRequested = settings.publishApp &&
            project.gradle.startParameter.taskNames.any { it.contains("publishConfiguredRelease", ignoreCase = true) }
        val releaseArtifactTaskRequested = project.gradle.startParameter.taskNames.any { taskName ->
            taskName.contains("bundleRelease", ignoreCase = true) ||
                taskName.contains("assembleRelease", ignoreCase = true) ||
                (
                    taskName.contains("publish", ignoreCase = true) &&
                        (taskName.contains("bundle", ignoreCase = true) || taskName.contains("apk", ignoreCase = true))
                    )
        } || configuredReleaseRequested
        if (releaseArtifactTaskRequested && !releaseSigningConfigured) {
            val missingProperties = missingReleaseSigningProperties
                .ifEmpty { setOf("android.release.keystoreFile (must point to an existing keystore)") }
                .joinToString()
            throw GradleException(
                "Release signing is required. Set $missingProperties in publish/config.properties."
            )
        }

        if (!releaseSigningConfigured) {
            return
        }

        val releaseUpload = android.signingConfigs.create("releaseUpload").apply {
            storeFile = releaseStoreFile
            storePassword = requireNotNull(settings.releaseStorePassword)
            keyAlias = requireNotNull(settings.releaseKeyAlias)
            keyPassword = requireNotNull(settings.releaseKeyPassword)
        }
        android.buildTypes.getByName("release").signingConfig = releaseUpload
    }
}

internal fun configurePlayPublishingTasks(
    project: Project,
    stagePlayPublishingData: TaskProvider<out Task>,
    cleanStagedPlayPublishingData: TaskProvider<out Task>,
    publishApp: Boolean,
    publishListing: Boolean,
) {
    project.tasks.configureEach {
        when (name) {
            "generateReleasePlayResources" -> mustRunAfter(stagePlayPublishingData)
            "publishReleaseBundle" -> if (publishApp) dependsOn(stagePlayPublishingData)
            "publishListing" -> if (publishListing) dependsOn(stagePlayPublishingData)
        }
    }

    project.rootProject.tasks.configureEach {
        if (name.startsWith("commitEditFor")) {
            finalizedBy(cleanStagedPlayPublishingData)
        }
    }

    project.tasks.register("publishConfiguredRelease") {
        group = "publishing"
        description = "Stages files from publish/ and runs the configured Android publishing actions."
        if (publishApp) {
            dependsOn("publishReleaseBundle")
        }
        if (publishListing) {
            dependsOn("publishListing")
        }
    }
}
