package com.michaelflisar.kmpdevtools

import com.michaelflisar.kmpdevtools.core.Target
import kotlin.test.Test
import kotlin.test.assertEquals

class TargetsTest {

    private val targets = Targets(*Target.entries.toTypedArray())

    @Test
    fun localBuildKeepsConfiguredTargets() {
        assertEquals(
            Target.entries.toList(),
            targets.targetsForBuild(
                publishMacBuildsOnly = false,
                publishNonMacBuildsOnly = false,
            ).targetsList,
        )
    }

    @Test
    fun publishMacBuildKeepsOnlyConfiguredAppleTargets() {
        assertEquals(
            Target.LIST_APPLE,
            targets.targetsForBuild(
                publishMacBuildsOnly = true,
                publishNonMacBuildsOnly = false,
            ).targetsList,
        )
    }

    @Test
    fun publishNonMacBuildKeepsOnlyConfiguredNonAppleTargets() {
        assertEquals(
            Target.entries.filterNot { it in Target.LIST_APPLE },
            targets.targetsForBuild(
                publishMacBuildsOnly = false,
                publishNonMacBuildsOnly = true,
            ).targetsList,
        )
    }

    @Test
    fun bothBuildPropertiesKeepConfiguredTargets() {
        assertEquals(
            Target.entries.toList(),
            targets.targetsForBuild(
                publishMacBuildsOnly = true,
                publishNonMacBuildsOnly = true,
            ).targetsList,
        )
    }
}
