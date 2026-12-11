package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.GradleException
import java.io.File
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlayPublishingSettingsTest {

    @Test
    fun readsRequiredAndOptionalSettings() {
        val settings = PlayPublishingSettings.from(properties().apply {
            setProperty("android.release.keystoreFile", "keys/upload.jks")
            setProperty("android.release.keystorePassword", "store-placeholder")
            setProperty("android.release.keyAlias", "upload")
            setProperty("android.release.keyPassword", "key-placeholder")
        }, File("publish/config.properties"))

        assertEquals(true, settings.publishApp)
        assertEquals(true, settings.publishListing)
        assertEquals(false, settings.iosEnabled)
        assertEquals("app/android", settings.androidProjectPath)
        assertEquals("src/main/play", settings.metadataPath)
        assertEquals("internal", settings.track)
        assertEquals("en-US", settings.language)
        assertEquals("keys/play.json", settings.credentialsPath)
        assertEquals("contact@example.com", settings.contact)
        assertEquals("", settings.contactPhone)
        assertEquals("https://example.com", settings.contactWebsite)
        assertEquals("keys/upload.jks", settings.releaseStoreFile)
        assertEquals("store-placeholder", settings.releaseStorePassword)
        assertEquals("upload", settings.releaseKeyAlias)
        assertEquals("key-placeholder", settings.releaseKeyPassword)
    }

    @Test
    fun ignoresLegacySigningPropertyNames() {
        val settings = PlayPublishingSettings.from(
            properties().apply {
                setProperty("releaseStoreFile", "keys/upload.jks")
                setProperty("releaseStorePassword", "store-placeholder")
                setProperty("releaseKeyAlias", "upload")
                setProperty("releaseKeyPassword", "key-placeholder")
            },
            File("publish/config.properties")
        )

        assertNull(settings.releaseStoreFile)
        assertNull(settings.releaseStorePassword)
        assertNull(settings.releaseKeyAlias)
        assertNull(settings.releaseKeyPassword)
    }

    @Test
    fun requiresCurrentConfigurationKeys() {
        val legacyKeys = mapOf(
            "android.actions.publishAppBundle" to "android.actions.publishApp",
            "android.project.path" to "android.projectPath",
            "android.project.metadataPath" to "android.metadataPath",
            "android.play.track" to "android.track",
            "ios.actions.publish" to "ios.enabled",
        )

        legacyKeys.forEach { (key, legacyKey) ->
            val values = properties().apply {
                remove(key)
                setProperty(legacyKey, "legacy-value")
            }
            val exception = assertFailsWith<GradleException> {
                PlayPublishingSettings.from(values, File("publish/config.properties"))
            }

            assertEquals(
                "Missing '$key' in ${File("publish/config.properties").path}",
                exception.message
            )
        }
    }

    @Test
    fun explicitDslSettingsOverrideFileValuesAndLeaveOtherDefaultsIntact() {
        val settings = PlayPublishingSettings.from(
            properties(),
            File("publish/config.properties")
        ).withOverrides(
            PlayPublishingOverrides(
                publishApp = false,
                publishListing = false,
                track = "beta",
                language = "de-DE",
                releaseKeyAlias = "override-alias",
            )
        )

        assertEquals(false, settings.publishApp)
        assertEquals(false, settings.publishListing)
        assertEquals("beta", settings.track)
        assertEquals("de-DE", settings.language)
        assertEquals("app/android", settings.androidProjectPath)
        assertEquals("src/main/play", settings.metadataPath)
        assertEquals("override-alias", settings.releaseKeyAlias)
    }

    @Test
    fun rejectsInvalidBooleanSettings() {
        val values = properties().apply {
            setProperty("android.actions.publishAppBundle", "sometimes")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "'android.actions.publishAppBundle' must be true or false in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun rejectsInvalidPublishListingSetting() {
        val values = properties().apply {
            setProperty("android.actions.publishListing", "sometimes")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "'android.actions.publishListing' must be true or false in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun reportsMissingPublishListingSettingEvenWhenLegacyKeysArePresent() {
        val values = properties().apply {
            remove("android.actions.publishListing")
            setProperty("android.enabled", "true")
            setProperty("android.updateListing", "true")
        }

        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(values, File("publish/config.properties"))
        }

        assertEquals(
            "Missing 'android.actions.publishListing' in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun reportsMissingRequiredSettingsWithoutLeakingValues() {
        val exception = assertFailsWith<GradleException> {
            PlayPublishingSettings.from(Properties(), File("publish/config.properties"))
        }

        assertEquals(
            "Missing 'android.actions.publishAppBundle' in ${File("publish/config.properties").path}",
            exception.message
        )
    }

    @Test
    fun requiresAllPlayContactSettings() {
        val requiredContactSettings = listOf(
            "android.play.contact.mail",
            "android.play.contact.phone",
            "android.play.contact.website",
        )

        requiredContactSettings.forEach { key ->
            val values = properties().apply { remove(key) }
            val exception = assertFailsWith<GradleException> {
                PlayPublishingSettings.from(values, File("publish/config.properties"))
            }

            assertEquals(
                "Missing '$key' in ${File("publish/config.properties").path}",
                exception.message
            )
        }
    }

    @Test
    fun rejectsBlankContactMailAndWebsite() {
        listOf(
            "android.play.contact.mail",
            "android.play.contact.website",
        ).forEach { key ->
            val values = properties().apply { setProperty(key, "  ") }
            val exception = assertFailsWith<GradleException> {
                PlayPublishingSettings.from(values, File("publish/config.properties"))
            }

            assertEquals(
                "Missing '$key' in ${File("publish/config.properties").path}",
                exception.message
            )
        }
    }

    private fun properties() = Properties().apply {
        setProperty("android.actions.publishAppBundle", "true")
        setProperty("android.actions.publishListing", "true")
        setProperty("ios.actions.publish", "false")
        setProperty("android.project.path", "app/android")
        setProperty("android.project.metadataPath", "src/main/play")
        setProperty("android.play.track", "internal")
        setProperty("android.play.language", "en-US")
        setProperty("android.play.credentialsPath", "keys/play.json")
        setProperty("android.play.contact.mail", "contact@example.com")
        setProperty("android.play.contact.phone", "")
        setProperty("android.play.contact.website", "https://example.com")
    }
}
