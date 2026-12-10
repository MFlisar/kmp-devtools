package com.michaelflisar.kmpdevtools

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CompileSdkVersionTest {

    @Test
    fun parsesApiLevelWithoutMinorLevel() {
        assertEquals(CompileSdkVersion(apiLevel = 37, minorApiLevel = null), parseCompileSdkVersion("37"))
    }

    @Test
    fun parsesApiLevelWithMinorLevel() {
        assertEquals(CompileSdkVersion(apiLevel = 37, minorApiLevel = 1), parseCompileSdkVersion("37.1"))
    }

    @Test
    fun rejectsMalformedValues() {
        listOf("", "37.", "37.1.2", "x37", "0", "999999999999").forEach { value ->
            assertFailsWith<IllegalArgumentException> {
                parseCompileSdkVersion(value)
            }
        }
    }
}
