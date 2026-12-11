package com.michaelflisar.kmpdevtools

import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test
import kotlin.test.assertNull

class BuildFilePluginTest {

    @Test
    fun doesNotRegisterPublishDsl() {
        val project = ProjectBuilder.builder().build()

        BuildFilePlugin().apply(project)

        assertNull(project.extensions.findByName("publish"))
    }
}
