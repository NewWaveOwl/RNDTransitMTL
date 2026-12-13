package com.example.rnd_transit_mtl.View.compass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AndroidHeadingAccuracyTest {
    @Test
    fun primaryWithoutAnErrorEstimateIsUnknownRatherThanLow() {
        assertEquals(AndroidHeadingAccuracy.Unknown, androidHeadingAccuracy(-1f))
        assertEquals(AndroidHeadingAccuracy.Unknown, androidHeadingAccuracy(null))
    }

    @Test
    fun unknownFallbackCannotOutrankPrimaryWithMeasuredLowAccuracy() {
        val fallback = androidHeadingAccuracy(-1f)
        val primary = androidHeadingAccuracy(0.8f)
        assertEquals(AndroidHeadingAccuracy.Low, primary)
        assertTrue(primary.priority(primary = true) > fallback.priority(primary = false))
        assertTrue(androidHeadingAccuracy(0.1f).priority(primary = false) > primary.priority(primary = true))
    }
}
