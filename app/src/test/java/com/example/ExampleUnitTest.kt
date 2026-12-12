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
        assertTrue(settings.autoExpandEnabled)
        assertEquals(4, settings.autoCollapseSeconds)
        assertEquals(30, settings.alarmLeadMinutes)
        assertEquals(15, settings.lowBatteryThreshold)
        assertEquals(SplitBubbleMode.TRIPLE, settings.splitBubbleMode)
        assertTrue(ActivityType.entries.all { settings.isActivityEnabled(it) })
        assertTrue(ActivityType.entries.all { settings.isAutoCollapseEnabled(it) })
        assertTrue(ActivityType.entries.contains(ActivityType.RINGER_MODE))
        assertTrue(ActivityType.entries.contains(ActivityType.DND_STATUS))
        assertTrue(ActivityType.entries.contains(ActivityType.HOTSPOT_STATUS))

        val disabledNav = settings.copy(
            enabledActivities = settings.enabledActivities + (ActivityType.MAPS_NAVIGATION to false),
            autoCollapseActivities = settings.autoCollapseActivities + (ActivityType.FLASHLIGHT to false)
        )
        assertFalse(disabledNav.isActivityEnabled(ActivityType.MAPS_NAVIGATION))
        assertFalse(disabledNav.isAutoCollapseEnabled(ActivityType.FLASHLIGHT))
        assertTrue(disabledNav.isAutoCollapseEnabled(ActivityType.CHARGING_STATE))

        val nonExpandable = listOf(
            ActivityType.HOTSPOT_STATUS,
            ActivityType.DND_STATUS,
            ActivityType.RINGER_MODE,
            ActivityType.WIFI_STATUS,
            ActivityType.NFC_STATUS,
            ActivityType.DEBUGGING_STATUS,
            ActivityType.CHARGING_STATE,
            ActivityType.LOW_BATTERY,
            ActivityType.BATTERY_SAVER
        )
        assertTrue(nonExpandable.none { it.isExpandable })
        assertTrue(ActivityType.FLASHLIGHT.isExpandable)
        assertTrue(ActivityType.MEDIA_PLAYER.isExpandable)
        assertTrue(ActivityType.CALL_ACTIVITY.isExpandable)

        val ringerPopup = IslandActivity.SystemPopupActivity(
            id = "popup_ringer",
            activityType = ActivityType.RINGER_MODE,
            title = "Silent",
            subtitle = "On",
            isPositive = false,
            stateVariant = 2
        )
        assertEquals(2, ringerPopup.stateVariant)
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
