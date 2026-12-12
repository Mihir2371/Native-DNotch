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
    val autoExpandEnabled: Boolean = true,
    val autoCollapseSeconds: Int = 4,
    val alarmLeadMinutes: Int = 30,
    val lowBatteryThreshold: Int = 15,
    val screenshotFolderUri: String? = null,
    val enabledActivities: Map<ActivityType, Boolean> = ActivityType.entries.associateWith { true },
    val autoCollapseActivities: Map<ActivityType, Boolean> = ActivityType.entries.associateWith { true }
) {
    fun isActivityEnabled(type: ActivityType): Boolean = enabledActivities[type] ?: true
    fun isAutoCollapseEnabled(type: ActivityType): Boolean = autoCollapseActivities[type] ?: true
}
