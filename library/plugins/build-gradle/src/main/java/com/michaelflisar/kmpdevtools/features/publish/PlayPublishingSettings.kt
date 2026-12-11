package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.GradleException
import java.io.File
import java.util.Properties

internal data class PlayPublishingSettings(
    val androidEnabled: Boolean,
    val updateListing: Boolean,
    val iosEnabled: Boolean,
    val androidProjectPath: String,
    val metadataPath: String,
    val track: String,
    val language: String,
    val credentialsPath: String,
    val releaseStoreFile: String?,
    val releaseStorePassword: String?,
    val releaseKeyAlias: String?,
    val releaseKeyPassword: String?,
) {

    fun withOverrides(overrides: PlayPublishingOverrides): PlayPublishingSettings = copy(
        androidEnabled = overrides.androidEnabled ?: androidEnabled,
        iosEnabled = overrides.iosEnabled ?: iosEnabled,
        metadataPath = overrides.metadataPath ?: metadataPath,
        track = overrides.track ?: track,
        language = overrides.language ?: language,
        credentialsPath = overrides.credentialsPath ?: credentialsPath,
        releaseStoreFile = overrides.releaseStoreFile ?: releaseStoreFile,
        releaseStorePassword = overrides.releaseStorePassword ?: releaseStorePassword,
        releaseKeyAlias = overrides.releaseKeyAlias ?: releaseKeyAlias,
        releaseKeyPassword = overrides.releaseKeyPassword ?: releaseKeyPassword,
    )

    companion object {

        fun load(file: File): PlayPublishingSettings {
            val properties = Properties().apply {
                file.inputStream().use(::load)
            }
            return from(properties, file)
        }

        fun from(properties: Properties, file: File): PlayPublishingSettings {
            fun required(name: String): String =
                properties.getProperty(name)?.trim()?.takeIf(String::isNotEmpty)
                    ?: throw GradleException("Missing '$name' in ${file.path}")

            fun boolean(name: String): Boolean =
                required(name).toBooleanStrictOrNull()
                    ?: throw GradleException("'$name' must be true or false in ${file.path}")

            fun optional(name: String): String? =
                properties.getProperty(name)?.trim()?.takeIf(String::isNotEmpty)

            return PlayPublishingSettings(
                androidEnabled = boolean("android.enabled"),
                updateListing = boolean("android.updateListing"),
                iosEnabled = boolean("ios.enabled"),
                androidProjectPath = required("android.projectPath"),
                metadataPath = required("android.metadataPath"),
                track = required("android.track"),
                language = required("android.play.language"),
                credentialsPath = required("android.play.credentialsPath"),
                releaseStoreFile = optional("releaseStoreFile"),
                releaseStorePassword = optional("releaseStorePassword"),
                releaseKeyAlias = optional("releaseKeyAlias"),
                releaseKeyPassword = optional("releaseKeyPassword"),
            )
        }
    }
}

internal data class PlayPublishingOverrides(
    val androidEnabled: Boolean? = null,
    val iosEnabled: Boolean? = null,
    val metadataPath: String? = null,
    val track: String? = null,
    val language: String? = null,
    val credentialsPath: String? = null,
    val releaseStoreFile: String? = null,
    val releaseStorePassword: String? = null,
    val releaseKeyAlias: String? = null,
    val releaseKeyPassword: String? = null,
)
