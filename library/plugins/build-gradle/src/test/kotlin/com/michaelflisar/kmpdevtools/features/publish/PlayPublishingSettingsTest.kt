package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.GradleException
import java.io.File
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlayPublishingSettingsTest {

    @Test
    fun readsRequiredAndOptionalSettings() {
        val settings = PlayPublishingSettings.from(properties().apply {
            setProperty("releaseStoreFile", "keys/upload.jks")
            setProperty("releaseStorePassword", "store-placeholder")
            setProperty("releaseKeyAlias", "upload")
            setProperty("releaseKeyPassword", "key-placeholder")
        }, File("publish/config.properties"))

        assertEquals(true, settings.androidEnabled)
        assertEquals(true, settings.updateListing)
        assertEquals(false, settings.iosEnabled)
        assertEquals("app/android", settings.androidProjectPath)
        assertEquals("src/main/play", settings.metadataPath)
        assertEquals("internal", settings.track)
        assertEquals("en-US", settings.language)
        assertEquals("keys/play.json", settings.credentialsPath)
        assertEquals("keys/upload.jks", settings.releaseStoreFile)
        assertEquals("store-placeholder", settings.releaseStorePassword)
        assertEquals("upload", settings.releaseKeyAlias)
        assertEquals("key-placeholder", settings.releaseKeyPassword)
    }

    @Test
    fun explicitDslSettingsOverrideFileValuesAndLeaveOtherDefaultsIntact() {
        val settings = PlayPublishingSettings.from(
            properties(),
            File("publish/config.properties")
        ).withOverrides(
            PlayPublishingOverrides(
                track = "beta",
                language = "de-DE",
                releaseKeyAlias = "override-alias",
            )
        )

        assertEquals("beta", settings.track)
        assertEquals("de-DE", settings.language)
        assertEquals("app/android", settings.androidProjectPath)
        assertEquals("src/main/play", settings.metadataPath)
        assertEquals("override-alias", settings.releaseKeyAlias)
    }

    @Test
    fun rejectsInvalidBooleanSettings() {
        val values = properties().apply {
            setProperty("android.enabled", "sometimes")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "'android.enabled' must be true or false in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun rejectsInvalidUpdateListingSetting() {
        val values = properties().apply {
            setProperty("android.updateListing", "sometimes")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "'android.updateListing' must be true or false in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun reportsMissingUpdateListingSetting() {
        val values = properties().apply {
            remove("android.updateListing")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "Missing 'android.updateListing' in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun reportsMissingRequiredSettingsWithoutLeakingValues() {
        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(Properties(), File("publish/config.properties"))
        }

        assertEquals(
            "Missing 'android.enabled' in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    private fun properties() = Properties().apply {
        setProperty("android.enabled", "true")
        setProperty("android.updateListing", "true")
        setProperty("ios.enabled", "false")
        setProperty("android.projectPath", "app/android")
        setProperty("android.metadataPath", "src/main/play")
        setProperty("android.track", "internal")
        setProperty("android.play.language", "en-US")
        setProperty("android.play.credentialsPath", "keys/play.json")
    }
}
