package com.example

import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.LiveTaskCategory
import com.example.model.ManeuverType
import com.example.model.PrivacyStatus
import com.example.model.SplitBubbleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun islandSettingsDefaultsAndTogglesAreValid() {
        val settings = IslandSettings()
        assertTrue(settings.islandEnabled)
        assertEquals(30, settings.alarmLeadMinutes)
        assertEquals(15, settings.lowBatteryThreshold)
        assertEquals(SplitBubbleMode.TRIPLE, settings.splitBubbleMode)
        assertTrue(ActivityType.entries.all { settings.isActivityEnabled(it) })

        val disabledNav = settings.copy(
            enabledActivities = settings.enabledActivities + (ActivityType.MAPS_NAVIGATION to false)
        )
        assertFalse(disabledNav.isActivityEnabled(ActivityType.MAPS_NAVIGATION))
    }

    @Test
    fun activityPrioritiesOrderCorrectly() {
        val call = IslandActivity.CallActivity(callerName = "Maya", subtitle = "Incoming", isIncoming = true)
        val nav = IslandActivity.NavigationActivity(
            maneuver = ManeuverType.TURN_RIGHT,
            distanceText = "250 m",
            instruction = "Turn right",
            etaText = "12 min"
        )
        val timer = IslandActivity.TimerActivity(totalDurationMs = 300_000L, endTimeMs = 400_000L)
        val sw = IslandActivity.StopwatchActivity()
        val task = IslandActivity.LiveTaskActivity(
            id = "t1",
            category = LiveTaskCategory.DELIVERY,
            title = "Order",
            subtitle = "ETA 4m",
            progress = 0.8f
        )
        val media = IslandActivity.MediaActivity(title = "Track", artist = "Artist", isPlaying = true)

        val sorted = listOf(media, task, sw, timer, nav, call).sortedByDescending { it.priority }
        assertEquals(call.id, sorted[0].id)
        assertEquals(nav.id, sorted[1].id)
        assertEquals(timer.id, sorted[2].id)
        assertEquals(sw.id, sorted[3].id)
        assertEquals(task.id, sorted[4].id)
        assertEquals(media.id, sorted[5].id)
    }

    @Test
    fun privacyStatusHasAnyDetectsActiveSensors() {
        assertFalse(PrivacyStatus().hasAny)
        assertTrue(PrivacyStatus(micActive = true).hasAny)
        assertTrue(PrivacyStatus(cameraActive = true).hasAny)
    }
}
