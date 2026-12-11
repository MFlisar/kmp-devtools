package com.michaelflisar.kmpdevtools

import com.michaelflisar.kmpdevtools.features.publish.PlayPublishingExtension
import com.michaelflisar.kmpdevtools.features.publish.PlayPublishingPlugin
import org.gradle.api.Plugin
import org.gradle.api.Project

class PublishPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val publishExtension = project.extensions.create(
            "publish",
            PlayPublishingExtension::class.java,
            project.objects
        )
        PlayPublishingPlugin.configure(project, publishExtension)
    }
}
