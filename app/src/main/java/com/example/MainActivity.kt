package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.LiveTestScreen
import com.example.ui.screens.ShortcutsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.NotchAuraTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NotchAuraTheme {
                NotchAuraRootScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun NotchAuraRootScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val expandedId by viewModel.expandedActivityId.collectAsStateWithLifecycle()
    val privacyStatus by viewModel.privacyStatus.collectAsStateWithLifecycle()
    val systemState by viewModel.systemState.collectAsStateWithLifecycle()
    val ramUsageMb by viewModel.ramUsageMb.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPerm = Settings.canDrawOverlays(context)
                hasNotifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (hasOverlayPerm && settings.islandEnabled && !overlayRunning) {
                    viewModel.startOverlayIfPermitted()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.persistScreenshotFolderUri(uri)
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianSurface,
                windowInsets = WindowInsets.navigationBars
            ) {
                val tabs = listOf(
                    Triple(stringResource(R.string.tab_studio), Icons.Filled.Tune, "nav_studio"),
                    Triple(stringResource(R.string.tab_activities), Icons.Filled.ToggleOn, "nav_activities"),
                    Triple(stringResource(R.string.tab_shortcuts), Icons.Filled.Bolt, "nav_shortcuts"),
                    Triple(stringResource(R.string.tab_triggers), Icons.Filled.PlayCircle, "nav_triggers")
                )
                tabs.forEachIndexed { idx, (title, icon, tag) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = {
                            if (settings.hapticFeedbackEnabled) viewModel.hardwareController.triggerHaptic()
                            selectedTab = idx
                        },
                        icon = { Icon(icon, contentDescription = title) },
                        label = { Text(title, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AuraCyan,
                            selectedTextColor = AuraCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = AuraCyan.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag(tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> StudioScreen(
                    viewModel = viewModel,
                    settings = settings,
                    activities = activities,
                    expandedActivityId = expandedId,
                    privacyStatus = privacyStatus,
                    systemState = systemState,
                    ramUsageMb = ramUsageMb,
                    overlayRunning = overlayRunning,
                    listenerConnected = listenerConnected,
                    hasOverlayPermission = hasOverlayPerm,
                    hasNotificationPermission = hasNotifPerm,
                    onRequestOverlayPermission = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    onRequestNotificationListener = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runtimePermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.READ_PHONE_STATE
                                )
                            )
                        }
                    },
                    onPickScreenshotFolder = { folderPickerLauncher.launch(null) }
                )

                1 -> ActivitiesScreen(
                    viewModel = viewModel,
                    settings = settings,
                    onPickScreenshotFolder = { folderPickerLauncher.launch(null) }
                )

                2 -> ShortcutsScreen(
                    viewModel = viewModel,
                    settings = settings,
                    systemState = systemState
                )

                3 -> LiveTestScreen(
                    viewModel = viewModel,
                    privacyStatus = privacyStatus
                )
            }
        }
    }
}
