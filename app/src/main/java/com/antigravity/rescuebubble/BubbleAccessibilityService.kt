package com.antigravity.rescuebubble

import android.accessibilityservice.AccessibilityService
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.antigravity.rescuebubble.ui.ControlButtonAdapter
import kotlin.math.hypot

/**
 * Service d'accessibilité central hébergeant la bulle flottante et le panneau de secours.
 * Conforme à la section 4, 5, 8 et 11 du brief.
 */
class BubbleAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var settingsStore: SettingsStore
    private lateinit var actionHandler: ActionHandler

    // Vues et paramètres WindowManager pour la bulle
    private var bubbleRootView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var bubbleIcon: ImageView? = null

    // Vues et paramètres WindowManager pour le panneau
    private var panelRootView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var panelAdapter: ControlButtonAdapter? = null
    private var isPanelOpen = false

    // Écran et dimensions
    private val displaySize = Point()
    private var screenWidth = 0
    private var screenHeight = 0
    private var bubbleSizePx = 0
    private var touchSlop = 0

    // Gestion de l'inactivité (baisse de l'opacité après 3 secondes)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val idleFadeRunnable = Runnable {
        fadeBubbleToIdle()
    }

    // Récepteur pour recharger les préférences depuis MainActivity
    private val settingsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_RELOAD_SETTINGS) {
                applyUpdatedSettings()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsStore = SettingsStore(this)
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        // Enregistrement du récepteur de mise à jour des réglages
        val filter = IntentFilter(ACTION_RELOAD_SETTINGS)
        registerReceiver(settingsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)

        // Initialisation de l'ActionHandler
        actionHandler = ActionHandler(
            service = this,
            onScreenshotVisibilityToggle = { visible ->
                setOverlayVisibilityForScreenshot(visible)
            },
            onTorchStateChanged = { _ ->
                mainHandler.post {
                    panelAdapter?.notifyDataSetChanged()
                }
            }
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "BubbleAccessibilityService connecté")
        updateScreenDimensions()
        initBubbleView()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // canRetrieveWindowContent est désactivé et aucun événement n'est écouté
    }

    override fun onInterrupt() {
        Log.w(TAG, "BubbleAccessibilityService interrompu")
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        try {
            unregisterReceiver(settingsReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur unregisterReceiver", e)
        }
        mainHandler.removeCallbacksAndMessages(null)
        actionHandler.release()
        removePanel()
        removeBubble()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateScreenDimensions()
        clampBubbleToScreenBounds()
    }

    /**
     * Calcule la taille de l'écran visible.
     */
    private fun updateScreenDimensions() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        bubbleSizePx = dpToPx(settingsStore.bubbleSizeDp)
    }

    /**
     * Initialise et ajoute la bulle flottante via WindowManager.
     */
    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    private fun initBubbleView() {
        if (bubbleRootView != null) return

        val inflater = LayoutInflater.from(this)
        bubbleRootView = inflater.inflate(R.layout.view_floating_bubble, null)
        bubbleIcon = bubbleRootView?.findViewById(R.id.bubbleIcon)

        val size = bubbleSizePx

        // Configuration des LayoutParams WindowManager
        // En accord avec l'Étape 1 du brief :
        // FLAG_SHOW_WHEN_LOCKED (déprécié) est testé pour maintenir la bulle sur l'écran de verrouillage
        @Suppress("DEPRECATION")
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED

        bubbleParams = WindowManager.LayoutParams(
            size,
            size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            // Restauration de la dernière position sauvegardée
            val initialX = if (settingsStore.isBubbleOnRightSide) {
                screenWidth - size
            } else {
                0
            }
            x = initialX
            y = settingsStore.bubblePosY.coerceIn(100, (screenHeight - size - 100).coerceAtLeast(100))
        }

        setupBubbleTouchListener()

        try {
            windowManager.addView(bubbleRootView, bubbleParams)
            resetIdleTimer()
        } catch (e: Exception) {
            Log.e(TAG, "Erreur addView bulle", e)
        }
    }

    /**
     * Gestion du glisser-déposer de la bulle et détection du clic.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupBubbleTouchListener() {
        val root = bubbleRootView ?: return

        root.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var startRawX = 0f
            private var startRawY = 0f
            private var isDragging = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                val params = bubbleParams ?: return false

                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        // Annuler le timer d'inactivité et restaurer l'opacité pleine
                        mainHandler.removeCallbacks(idleFadeRunnable)
                        bubbleRootView?.alpha = 1.0f

                        startX = params.x
                        startY = params.y
                        startRawX = event.rawX
                        startRawY = event.rawY
                        isDragging = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaX = event.rawX - startRawX
                        val deltaY = event.rawY - startRawY

                        if (!isDragging && hypot(deltaX.toDouble(), deltaY.toDouble()) > touchSlop) {
                            isDragging = true
                            if (isPanelOpen) {
                                closePanel()
                            }
                        }

                        if (isDragging) {
                            params.x = (startX + deltaX).toInt()
                            params.y = (startY + deltaY).toInt().coerceIn(0, screenHeight - bubbleSizePx)
                            try {
                                windowManager.updateViewLayout(bubbleRootView, params)
                            } catch (e: Exception) {
                                Log.e(TAG, "Erreur updateViewLayout bulle", e)
                            }
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (isDragging) {
                            // Aimantation au bord gauche ou droit
                            snapToNearestEdge()
                        } else {
                            // Clic simple : basculer l'affichage du panneau
                            togglePanel()
                        }
                        resetIdleTimer()
                        return true
                    }
                }
                return false
            }
        })
    }

    /**
     * Aimante la bulle au bord gauche (x=0) ou droit (x=screenWidth - bubbleSizePx).
     */
    private fun snapToNearestEdge() {
        val params = bubbleParams ?: return
        val currentX = params.x
        val midScreen = screenWidth / 2
        val targetX = if (currentX + (bubbleSizePx / 2) < midScreen) {
            0
        } else {
            screenWidth - bubbleSizePx
        }
        val isRight = targetX != 0

        // Animation fluide d'aimantation
        val animator = ValueAnimator.ofInt(currentX, targetX)
        animator.duration = 200
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { va ->
            params.x = va.animatedValue as Int
            try {
                windowManager.updateViewLayout(bubbleRootView, params)
            } catch (e: Exception) {
                // Vue potentiellement détachée
            }
        }
        animator.start()

        // Sauvegarde de la position
        settingsStore.saveBubblePosition(targetX, params.y, isRight)
    }

    /**
     * Clampe la bulle pour qu'elle reste dans l'écran suite à une rotation.
     */
    private fun clampBubbleToScreenBounds() {
        val params = bubbleParams ?: return
        val isRight = settingsStore.isBubbleOnRightSide
        params.x = if (isRight) (screenWidth - bubbleSizePx).coerceAtLeast(0) else 0
        params.y = params.y.coerceIn(50, (screenHeight - bubbleSizePx - 50).coerceAtLeast(50))
        try {
            windowManager.updateViewLayout(bubbleRootView, params)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur clampBubbleToScreenBounds", e)
        }
    }

    /**
     * Baisse l'opacité de la bulle après 3 secondes d'inactivité.
     */
    private fun resetIdleTimer() {
        mainHandler.removeCallbacks(idleFadeRunnable)
        bubbleRootView?.alpha = 1.0f
        mainHandler.postDelayed(idleFadeRunnable, 3000)
    }

    private fun fadeBubbleToIdle() {
        if (!isPanelOpen && bubbleRootView != null) {
            bubbleRootView?.animate()
                ?.alpha(settingsStore.idleOpacity)
                ?.setDuration(400)
                ?.start()
        }
    }

    /**
     * Ouvre ou ferme le panneau de boutons.
     */
    private fun togglePanel() {
        if (isPanelOpen) {
            closePanel()
        } else {
            openPanel()
        }
    }

    /**
     * Ouvre le panneau avec la grille de boutons.
     */
    @SuppressLint("InflateParams")
    private fun openPanel() {
        if (isPanelOpen || panelRootView != null) return

        val inflater = LayoutInflater.from(this)
        panelRootView = inflater.inflate(R.layout.view_control_panel, null)

        val rvButtons = panelRootView?.findViewById<RecyclerView>(R.id.rvButtons)
        val panelBackdrop = panelRootView?.findViewById<View>(R.id.panelBackdrop)
        val panelContainer = panelRootView?.findViewById<View>(R.id.panelContainer)

        // Ajuster la position verticale du dock près de la bulle pour un accès immédiat au pouce
        val containerParams = panelContainer?.layoutParams as? FrameLayout.LayoutParams
        if (containerParams != null && bubbleParams != null) {
            val targetY = (bubbleParams!!.y - dpToPx(16)).coerceIn(
                dpToPx(60),
                (screenHeight - dpToPx(120)).coerceAtLeast(dpToPx(60))
            )
            containerParams.gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
            containerParams.topMargin = targetY
            panelContainer.layoutParams = containerParams
        }

        // Fermer si clic en dehors du panneau
        panelBackdrop?.setOnClickListener {
            closePanel()
        }

        // Configuration du dock horizontal (5 boutons visibles avec défilement fluide)
        rvButtons?.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        val enabledActions = settingsStore.loadButtonConfigs()
            .filter { it.enabled }
            .map { it.actionType }

        panelAdapter = ControlButtonAdapter(
            context = this,
            actions = enabledActions,
            isHapticEnabled = { settingsStore.isHapticEnabled },
            isTorchOn = { actionHandler.isTorchOn },
            onActionTriggered = { action, isRepeat ->
                actionHandler.execute(action)

                // Les boutons volume ne ferment pas le panneau pour permettre l'appui continu
                if (!action.isVolumeAction && !isRepeat && settingsStore.isAutoClosePanelEnabled) {
                    closePanel()
                }
            }
        )
        rvButtons?.adapter = panelAdapter

        // LayoutParams plein écran pour le panneau afin de détecter le toucher extérieur
        @Suppress("DEPRECATION")
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED

        panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        try {
            windowManager.addView(panelRootView, panelParams)
            isPanelOpen = true
            // Garder la bulle opaque tant que le panneau est ouvert
            bubbleRootView?.alpha = 1.0f
            mainHandler.removeCallbacks(idleFadeRunnable)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur addView panneau", e)
        }
    }

    /**
     * Ferme le panneau.
     */
    fun closePanel() {
        if (!isPanelOpen || panelRootView == null) return
        removePanel()
        isPanelOpen = false
        resetIdleTimer()
    }

    private fun removePanel() {
        try {
            if (panelRootView != null) {
                windowManager.removeViewImmediate(panelRootView)
                panelRootView = null
                panelParams = null
                panelAdapter = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erreur removePanel", e)
        }
    }

    private fun removeBubble() {
        try {
            if (bubbleRootView != null) {
                windowManager.removeViewImmediate(bubbleRootView)
                bubbleRootView = null
                bubbleParams = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erreur removeBubble", e)
        }
    }

    /**
     * Masque ou réaffiche l'overlay lors de la capture d'écran.
     */
    private fun setOverlayVisibilityForScreenshot(visible: Boolean) {
        mainHandler.post {
            val visibility = if (visible) View.VISIBLE else View.INVISIBLE
            bubbleRootView?.visibility = visibility
            panelRootView?.visibility = visibility
        }
    }

    /**
     * Met à jour dynamiquement les propriétés de la bulle lorsque modifiées dans l'activité.
     */
    private fun applyUpdatedSettings() {
        mainHandler.post {
            val newSizePx = dpToPx(settingsStore.bubbleSizeDp)
            if (newSizePx != bubbleSizePx) {
                bubbleSizePx = newSizePx
                bubbleParams?.let { params ->
                    params.width = bubbleSizePx
                    params.height = bubbleSizePx
                    try {
                        windowManager.updateViewLayout(bubbleRootView, params)
                    } catch (e: Exception) {
                        Log.e(TAG, "Erreur mise à jour taille bulle", e)
                    }
                }
            }

            // Rafraîchir les boutons du panneau s'il est ouvert
            if (isPanelOpen) {
                val updatedActions = settingsStore.loadButtonConfigs()
                    .filter { it.enabled }
                    .map { it.actionType }
                panelAdapter?.updateActions(updatedActions)
            }
            resetIdleTimer()
        }
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density + 0.5f).toInt()
    }

    companion object {
        private const val TAG = "BubbleAccessibility"
        const val ACTION_RELOAD_SETTINGS = "com.antigravity.rescuebubble.ACTION_RELOAD_SETTINGS"

        @Volatile
        var instance: BubbleAccessibilityService? = null
            private set

        fun isRunning(): Boolean = instance != null
    }
}
