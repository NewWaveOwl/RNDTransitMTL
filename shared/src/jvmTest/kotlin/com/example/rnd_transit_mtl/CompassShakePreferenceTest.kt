/*
 * Main author(s): Jimmy (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.View.compass.CompassShakePreference
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompassShakePreferenceTest {
    @Test
    fun switchingOffAndBackOnPersistsAcrossPreferenceInstances() {
        val properties = Properties()
        val preference = CompassShakePreference(PropertiesSettings(properties))
        assertTrue(preference.enabled)

        preference.updateEnabled(false)
        assertFalse(preference.enabled)
        val reopened = CompassShakePreference(PropertiesSettings(properties))
        assertFalse(reopened.enabled)

        reopened.updateEnabled(true)
        assertTrue(CompassShakePreference(PropertiesSettings(properties)).enabled)
    }
}
