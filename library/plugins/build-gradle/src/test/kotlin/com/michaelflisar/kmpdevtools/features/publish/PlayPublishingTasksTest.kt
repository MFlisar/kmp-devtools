package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayPublishingTasksTest {

    @Test
    fun publishesListingAndStagesItsMetadataWhenEnabled() {
        val project = ProjectBuilder.builder().build()
        val stage = project.tasks.register("stagePlayPublishingData")
        val clean = project.tasks.register("cleanStagedPlayPublishingData")
        project.tasks.register("generateReleasePlayResources")
        project.tasks.register("publishReleaseBundle")
        project.tasks.register("publishListing")

        configurePlayPublishingTasks(project, stage, clean, updateListing = true)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertTrue("publishReleaseBundle" in configuredDependencies)
        assertTrue("publishListing" in configuredDependencies)

        val listing = project.tasks.named("publishListing").get()
        assertTrue(stage.get() in listing.taskDependencies.getDependencies(listing))
    }

    @Test
    fun publishesOnlyBundleWhenListingUpdatesAreDisabled() {
        val project = ProjectBuilder.builder().build()
        val stage = project.tasks.register("stagePlayPublishingData")
        val clean = project.tasks.register("cleanStagedPlayPublishingData")
        project.tasks.register("generateReleasePlayResources")
        project.tasks.register("publishReleaseBundle")
        project.tasks.register("publishListing")

        configurePlayPublishingTasks(project, stage, clean, updateListing = false)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertTrue("publishReleaseBundle" in configuredDependencies)
        assertFalse("publishListing" in configuredDependencies)

        val releaseBundle = project.tasks.named("publishReleaseBundle").get()
        assertTrue(stage.get() in releaseBundle.taskDependencies.getDependencies(releaseBundle))
    }
}
