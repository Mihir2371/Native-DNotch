package com.example

import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.LiveTaskCategory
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

        val disabledCall = settings.copy(
            enabledActivities = settings.enabledActivities + (ActivityType.CALL_ACTIVITY to false)
        )
        assertFalse(disabledCall.isActivityEnabled(ActivityType.CALL_ACTIVITY))
    }

    @Test
    fun activityPrioritiesOrderCorrectly() {
        val call = IslandActivity.CallActivity(callerName = "Maya", subtitle = "Incoming", isIncoming = true)
        val task = IslandActivity.LiveTaskActivity(
            id = "t1",
            category = LiveTaskCategory.DELIVERY,
            title = "Order",
            subtitle = "ETA 4m",
            progress = 0.8f
        )
        val media = IslandActivity.MediaActivity(title = "Track", artist = "Artist", isPlaying = true)

        val sorted = listOf(media, task, call).sortedByDescending { it.priority }
        assertEquals(call.id, sorted[0].id)
        assertEquals(task.id, sorted[1].id)
        assertEquals(media.id, sorted[2].id)
    }

    @Test
    fun privacyStatusHasAnyDetectsActiveSensors() {
        assertFalse(PrivacyStatus().hasAny)
        assertTrue(PrivacyStatus(micActive = true).hasAny)
        assertTrue(PrivacyStatus(cameraActive = true).hasAny)
    }
}
