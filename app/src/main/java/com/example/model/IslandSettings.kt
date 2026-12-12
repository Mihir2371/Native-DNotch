package com.example.model

data class IslandSettings(
    val islandEnabled: Boolean = true,
    val styleMode: IslandStyleMode = IslandStyleMode.DYNAMIC_ISLAND,
    val splitBubbleMode: SplitBubbleMode = SplitBubbleMode.TRIPLE,
    val widthScale: Float = 1.0f,
    val heightDp: Float = 34f,
    val offsetXdp: Float = 0f,
    val offsetYdp: Float = 8f,
    val cornerRadiusDp: Float = 24f,
    val hapticFeedbackEnabled: Boolean = true,
    val alarmLeadMinutes: Int = 30,
    val lowBatteryThreshold: Int = 15,
    val screenshotFolderUri: String? = null,
    val enabledActivities: Map<ActivityType, Boolean> = ActivityType.entries.associateWith { true },
    val enabledShortcuts: List<ShortcutAction> = listOf(
        ShortcutAction.FLASHLIGHT,
        ShortcutAction.WIFI,
        ShortcutAction.BLUETOOTH,
        ShortcutAction.ROTATION_LOCK,
        ShortcutAction.VOICE_RECORD,
        ShortcutAction.BATTERY_SAVER
    )
) {
    fun isActivityEnabled(type: ActivityType): Boolean = enabledActivities[type] ?: true
}
