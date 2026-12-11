package com.michaelflisar.kmpdevtools.features.publish

import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayPublishingTasksTest {

    @Test
    fun publishesAppAndListingAndStagesTheirMetadataWhenEnabled() {
        val project = ProjectBuilder.builder().build()
        val stage = project.tasks.register("stagePlayPublishingData")
        val clean = project.tasks.register("cleanStagedPlayPublishingData")
        project.tasks.register("generateReleasePlayResources")
        project.tasks.register("publishReleaseBundle")
        project.tasks.register("publishListing")

        configurePlayPublishingTasks(project, stage, clean, publishApp = true, publishListing = true)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertTrue("publishReleaseBundle" in configuredDependencies)
        assertTrue("publishListing" in configuredDependencies)

        val listing = project.tasks.named("publishListing").get()
        assertTrue(stage.get() in listing.taskDependencies.getDependencies(listing))
        val releaseBundle = project.tasks.named("publishReleaseBundle").get()
        assertTrue(stage.get() in releaseBundle.taskDependencies.getDependencies(releaseBundle))
    }

    @Test
    fun publishesOnlyAppWhenListingIsDisabled() {
        val project = ProjectBuilder.builder().build()
        val stage = project.tasks.register("stagePlayPublishingData")
        val clean = project.tasks.register("cleanStagedPlayPublishingData")
        project.tasks.register("generateReleasePlayResources")
        project.tasks.register("publishReleaseBundle")
        project.tasks.register("publishListing")

        configurePlayPublishingTasks(project, stage, clean, publishApp = true, publishListing = false)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertTrue("publishReleaseBundle" in configuredDependencies)
        assertFalse("publishListing" in configuredDependencies)

        val releaseBundle = project.tasks.named("publishReleaseBundle").get()
        assertTrue(stage.get() in releaseBundle.taskDependencies.getDependencies(releaseBundle))
        val listing = project.tasks.named("publishListing").get()
        assertFalse(stage.get() in listing.taskDependencies.getDependencies(listing))
    }

    @Test
    fun publishesOnlyListingWhenAppPublishingIsDisabled() {
        val project = projectWithPublishingTasks()
        val stage = project.tasks.named("stagePlayPublishingData")
        val clean = project.tasks.named("cleanStagedPlayPublishingData")

        configurePlayPublishingTasks(project, stage, clean, publishApp = false, publishListing = true)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertFalse("publishReleaseBundle" in configuredDependencies)
        assertTrue("publishListing" in configuredDependencies)

        val listing = project.tasks.named("publishListing").get()
        assertTrue(stage.get() in listing.taskDependencies.getDependencies(listing))
        val releaseBundle = project.tasks.named("publishReleaseBundle").get()
        assertFalse(stage.get() in releaseBundle.taskDependencies.getDependencies(releaseBundle))
    }

    @Test
    fun addsNoPublishActionsWhenBothAreDisabled() {
        val project = projectWithPublishingTasks()
        val stage = project.tasks.named("stagePlayPublishingData")
        val clean = project.tasks.named("cleanStagedPlayPublishingData")

        configurePlayPublishingTasks(project, stage, clean, publishApp = false, publishListing = false)

        val configuredRelease = project.tasks.named("publishConfiguredRelease").get()
        val configuredDependencies = configuredRelease.taskDependencies
            .getDependencies(configuredRelease)
            .map { it.name }
        assertFalse("publishReleaseBundle" in configuredDependencies)
        assertFalse("publishListing" in configuredDependencies)
    }

    private fun projectWithPublishingTasks(): Project {
        val project = ProjectBuilder.builder().build()
        project.tasks.register("stagePlayPublishingData")
        project.tasks.register("cleanStagedPlayPublishingData")
        project.tasks.register("generateReleasePlayResources")
        project.tasks.register("publishReleaseBundle")
        project.tasks.register("publishListing")
        return project
    }
}
