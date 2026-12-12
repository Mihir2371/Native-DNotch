package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslandStateStore
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.LiveTaskCategory
import com.example.model.RecordingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches NotchAura`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NotchAura", appName)
    }

    @Test
    fun `activity toggles filter out disabled activities`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = IslandStateStore(context)

        val disabledMap = ActivityType.entries.associateWith { it != ActivityType.MEDIA_PLAYER }
        store.updateSettingsSnapshot(IslandSettings(enabledActivities = disabledMap))

        store.pushActivity(
            IslandActivity.MediaActivity(title = "Track", artist = "Artist", isPlaying = true)
        )
        assertTrue(store.activities.value.isEmpty())

        store.pushActivity(
            IslandActivity.LiveTaskActivity(
                id = "dl_1",
                category = LiveTaskCategory.DOWNLOAD,
                title = "Update",
                subtitle = "50%",
                progress = 0.5f
            )
        )
        assertEquals(1, store.activities.value.size)
    }

    @Test
    fun `activities sort by priority and recording pause stop works`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = IslandStateStore(context)

        store.pushActivity(IslandActivity.MediaActivity(title = "Song", artist = "Artist", isPlaying = true))
        store.pushActivity(IslandActivity.CallActivity(callerName = "Maya", subtitle = "Incoming", isIncoming = true))

        assertEquals(2, store.activities.value.size)
        assertTrue(store.activities.value.first() is IslandActivity.CallActivity)

        store.startOrUpdateRecording(RecordingMode.VOICE)
        val rec = store.activities.value.filterIsInstance<IslandActivity.RecordingActivity>().first()
        assertFalse(rec.isPaused)

        store.toggleRecordingPause()
        val pausedRec = store.activities.value.filterIsInstance<IslandActivity.RecordingActivity>().first()
        assertTrue(pausedRec.isPaused)

        store.stopRecording()
        assertTrue(store.activities.value.none { it is IslandActivity.RecordingActivity })
        assertTrue(store.activities.value.any { it is IslandActivity.CaptureCompleteActivity })
    }
}
