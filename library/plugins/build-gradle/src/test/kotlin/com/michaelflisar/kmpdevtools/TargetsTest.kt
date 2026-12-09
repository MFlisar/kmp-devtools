package com.michaelflisar.kmpdevtools

import com.michaelflisar.kmpdevtools.core.Target
import kotlin.test.Test
import kotlin.test.assertEquals

class TargetsTest {

    private val targets = Targets(*Target.entries.toTypedArray())

    @Test
    fun allConfiguredTargetsRemainAvailable() {
        assertEquals(Target.entries.toList(), targets.targetsList)
    }
}
