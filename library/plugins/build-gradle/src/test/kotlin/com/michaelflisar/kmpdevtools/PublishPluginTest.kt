package com.michaelflisar.kmpdevtools

import com.michaelflisar.kmpdevtools.features.publish.PlayPublishingExtension
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PublishPluginTest {

    @Test
    fun registersPublishDsl() {
        val project = ProjectBuilder.builder().build()

        PublishPlugin().apply(project)

        val extension = project.extensions.getByName("publish")
        assertIs<PlayPublishingExtension>(extension)
        extension.track.set("beta")
        assertEquals("beta", extension.track.get())
    }
}
