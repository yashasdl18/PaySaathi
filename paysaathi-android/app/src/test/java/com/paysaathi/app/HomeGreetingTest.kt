package com.paysaathi.app

import com.paysaathi.app.ui.screens.PlaceholderFeature
import com.paysaathi.app.ui.screens.greetingPrefixForHour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGreetingTest {

    @Test
    fun greetingPrefix_adaptsToMorningAfternoonEvening() {
        assertEquals("Good Morning", greetingPrefixForHour(5))
        assertEquals("Good Morning", greetingPrefixForHour(11))
        assertEquals("Good Afternoon", greetingPrefixForHour(12))
        assertEquals("Good Afternoon", greetingPrefixForHour(16))
        assertEquals("Good Evening", greetingPrefixForHour(17))
        assertEquals("Good Evening", greetingPrefixForHour(23))
        assertEquals("Good Evening", greetingPrefixForHour(2))
    }

    @Test
    fun placeholderFeatures_haveUniqueRoutesAndNonEmptyCopy() {
        val routes = PlaceholderFeature.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        PlaceholderFeature.entries.forEach { feature ->
            assertTrue(feature.title.isNotBlank())
            assertTrue(feature.description.isNotBlank())
            assertTrue(feature.highlights.isNotEmpty())
        }
    }
}
