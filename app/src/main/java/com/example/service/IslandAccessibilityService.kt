package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.NotchAuraApp
import com.example.model.IslandSettings
import com.example.model.IslandStyleMode
import com.example.ui.island.DynamicIslandCapsuleHost
import com.example.ui.theme.NotchAuraTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var windowResizeJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        val app = application as? NotchAuraApp ?: return
        app.islandStateStore.setOverlayRunning(true)

        serviceScope.launch {
            combine(
                app.settingsRepository.settingsFlow,
                app.islandStateStore.expandedActivityId,
                app.islandStateStore.activities
            ) { settings, expandedId, activities ->
                val isExpanded = expandedId != null && activities.any { it.id == expandedId }
                settings to isExpanded
            }.collect { (settings, isExpanded) ->
                if (settings.islandEnabled) {
                    if (overlayView == null) {
                        attachAccessibilityOverlay(app, settings, isExpanded)
                    } else {
                        if (!isExpanded) updateWindowFocusability(false)
                        scheduleOverlaySizeUpdate(settings, isExpanded)
                    }
                } else {
                    windowResizeJob?.cancel()
                    detachAccessibilityOverlay()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Event types are intentionally empty to keep memory and CPU usage near zero.
    }

    override fun onInterrupt() {
        windowResizeJob?.cancel()
        detachAccessibilityOverlay()
    }

    override fun onDestroy() {
        val app = application as? NotchAuraApp
        app?.islandStateStore?.setOverlayRunning(false)
        windowResizeJob?.cancel()
        detachAccessibilityOverlay()
        if (instance === this) instance = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            resources.displayMetrics
        ).roundToInt()
    }

    private fun computeOverlayWidthPx(): Int {
        return resources.displayMetrics.widthPixels.coerceAtLeast(1)
    }

    private fun computeOverlayHeightPx(settings: IslandSettings, isExpanded: Boolean): Int {
        val topOffsetDp = if (settings.styleMode == IslandStyleMode.IPHONE_13_NOTCH) 0f else settings.offsetYdp
        val contentHeightDp = if (isExpanded) 248f else (settings.heightDp + 22f)
        return dpToPx(topOffsetDp + contentHeightDp).coerceAtLeast(1)
    }

    private fun scheduleOverlaySizeUpdate(settings: IslandSettings, isExpanded: Boolean) {
        val targetWidth = computeOverlayWidthPx()
        val targetHeight = computeOverlayHeightPx(settings, isExpanded)
        val params = layoutParams ?: return
        if (params.width == targetWidth && params.height == targetHeight) return

        windowResizeJob?.cancel()
        if (targetHeight > params.height || targetWidth > params.width) {
            applyOverlaySize(targetWidth, targetHeight)
        } else {
            // Wait for spring collapse animation / geometry slider drag to settle before shrinking surface
            windowResizeJob = serviceScope.launch {
                delay(if (isExpanded) 120L else 380L)
                applyOverlaySize(targetWidth, targetHeight)
            }
        }
    }

    private fun applyOverlaySize(widthPx: Int, heightPx: Int) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        if (params.width == widthPx && params.height == heightPx) return
        params.width = widthPx
        params.height = heightPx
        runCatching { wm.updateViewLayout(view, params) }
    }

    private fun attachAccessibilityOverlay(
        app: NotchAuraApp,
        initialSettings: IslandSettings,
        initialExpanded: Boolean
    ) {
        if (overlayView != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val owner = OverlayLifecycleOwner().apply {
            performRestore()
            handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            handleLifecycleEvent(Lifecycle.Event.ON_START)
            handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        overlayLifecycleOwner = owner

        val params = WindowManager.LayoutParams(
            computeOverlayWidthPx(),
            computeOverlayHeightPx(initialSettings, initialExpanded),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            title = "NotchAuraOverlay"
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val settings by app.settingsRepository.settingsFlow.collectAsState(initial = initialSettings)
                val activities by app.islandStateStore.activities.collectAsState()
                val expandedId by app.islandStateStore.expandedActivityId.collectAsState()
                val privacy by app.islandStateStore.privacyStatus.collectAsState()
                val systemState by app.islandStateStore.systemState.collectAsState()
                val isExpanded = expandedId != null && activities.any { it.id == expandedId }

                NotchAuraTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isExpanded) {
                                    Modifier.pointerInput(expandedId) {
                                        detectTapGestures {
                                            updateWindowFocusability(false)
                                            app.islandStateStore.setExpandedActivity(null)
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (settings.islandEnabled) {
                            DynamicIslandCapsuleHost(
                                settings = settings,
                                activities = activities,
                                expandedActivityId = expandedId,
                                privacyStatus = privacy,
                                systemState = systemState,
                                stateStore = app.islandStateStore,
                                hardwareController = app.hardwareController,
                                onRequestTextInputFocus = { needsKeyboard ->
                                    updateWindowFocusability(needsKeyboard)
                                }
                            )
                        }
                    }
                }
            }
        }

        val container = object : FrameLayout(this) {
            override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
                if (ev?.actionMasked == MotionEvent.ACTION_OUTSIDE &&
                    app.islandStateStore.expandedActivityId.value != null
                ) {
                    updateWindowFocusability(false)
                    app.islandStateStore.setExpandedActivity(null)
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }

        overlayView = container
        runCatching { wm.addView(container, params) }
    }

    private fun updateWindowFocusability(focusable: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val wm = windowManager ?: return
        val desiredFlags = if (focusable) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
        if (params.flags == desiredFlags) return
        params.flags = desiredFlags
        runCatching { wm.updateViewLayout(view, params) }
    }

    private fun detachAccessibilityOverlay() {
        overlayLifecycleOwner?.apply {
            handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        overlayLifecycleOwner = null
        overlayView?.let { view ->
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        overlayView = null
    }

    private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            registry.handleLifecycleEvent(event)
        }
    }

    companion object {
        @Volatile
        private var instance: IslandAccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun isEnabledInSettings(context: Context): Boolean {
            if (instance != null) return true
            val expectedComponent = ComponentName(context, IslandAccessibilityService::class.java).flattenToString()
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                    return true
                }
            }
            return false
        }
    }
}
