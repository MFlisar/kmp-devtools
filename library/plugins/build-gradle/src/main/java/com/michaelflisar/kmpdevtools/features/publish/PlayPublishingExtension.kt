package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject

open class PlayPublishingExtension @Inject constructor(objects: ObjectFactory) {

    val publishApp: Property<Boolean> = objects.property(Boolean::class.java)
    val publishListing: Property<Boolean> = objects.property(Boolean::class.java)
    val iosEnabled: Property<Boolean> = objects.property(Boolean::class.java)
    val metadataPath: Property<String> = objects.property(String::class.java)
    val track: Property<String> = objects.property(String::class.java)
    val language: Property<String> = objects.property(String::class.java)
    val credentialsPath: Property<String> = objects.property(String::class.java)

    val releaseStoreFile: Property<String> = objects.property(String::class.java)
    val releaseStorePassword: Property<String> = objects.property(String::class.java)
    val releaseKeyAlias: Property<String> = objects.property(String::class.java)
    val releaseKeyPassword: Property<String> = objects.property(String::class.java)

    internal fun overrides() = PlayPublishingOverrides(
        publishApp = publishApp.orNull,
        publishListing = publishListing.orNull,
        iosEnabled = iosEnabled.orNull,
        metadataPath = metadataPath.orNull,
        track = track.orNull,
        language = language.orNull,
        credentialsPath = credentialsPath.orNull,
        releaseStoreFile = releaseStoreFile.orNull,
        releaseStorePassword = releaseStorePassword.orNull,
        releaseKeyAlias = releaseKeyAlias.orNull,
        releaseKeyPassword = releaseKeyPassword.orNull,
    )

    internal fun hasOverrides(): Boolean = listOf(
        publishApp.isPresent,
        publishListing.isPresent,
        iosEnabled.isPresent,
        metadataPath.isPresent,
        track.isPresent,
        language.isPresent,
        credentialsPath.isPresent,
        releaseStoreFile.isPresent,
        releaseStorePassword.isPresent,
        releaseKeyAlias.isPresent,
        releaseKeyPassword.isPresent,
    ).any { it }
}
