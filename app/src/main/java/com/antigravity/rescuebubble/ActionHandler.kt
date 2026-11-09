package com.antigravity.rescuebubble

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent

/**
 * Exécuteur d'actions pour la bulle flottante de secours.
 * Implémente toutes les actions de la section 6 du brief.
 */
class ActionHandler(
    private val service: AccessibilityService,
    private val onScreenshotVisibilityToggle: (visible: Boolean) -> Unit,
    private val onTorchStateChanged: (enabled: Boolean) -> Unit
) {

    private val audioManager = service.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = service.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var rearCameraIdWithFlash: String? = null
    var isTorchOn: Boolean = false
        private set

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            super.onTorchModeChanged(cameraId, enabled)
            if (cameraId == rearCameraIdWithFlash) {
                isTorchOn = enabled
                onTorchStateChanged(enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            super.onTorchModeUnavailable(cameraId)
            if (cameraId == rearCameraIdWithFlash) {
                isTorchOn = false
                onTorchStateChanged(false)
            }
        }
    }

    init {
        initFlashlight()
    }

    private fun initFlashlight() {
        try {
            cameraManager.registerTorchCallback(torchCallback, mainHandler)
            for (id in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true

                if (facing == CameraCharacteristics.LENS_FACING_BACK && hasFlash) {
                    rearCameraIdWithFlash = id
                    break
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors de l'initialisation de la lampe torche", e)
        }
    }

    fun release() {
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur unregisterTorchCallback", e)
        }
    }

    /**
     * Exécute l'action demandée.
     */
    fun execute(actionType: ActionType) {
        when (actionType) {
            ActionType.HOME -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
            ActionType.BACK -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            ActionType.RECENTS -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            }
            ActionType.NOTIFICATIONS -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }
            ActionType.QUICK_SETTINGS -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            }
            ActionType.POWER_DIALOG, ActionType.RESTART -> {
                // Redémarrer ouvre également le menu power (seule méthode autorisée sans root)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            }
            ActionType.LOCK_SCREEN -> {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }
            ActionType.SCREENSHOT -> {
                takeScreenshotWithTemporization()
            }
            ActionType.VOLUME_UP -> {
                adjustVolume(AudioManager.ADJUST_RAISE)
            }
            ActionType.VOLUME_DOWN -> {
                adjustVolume(AudioManager.ADJUST_LOWER)
            }
            ActionType.VOLUME_MUTE -> {
                adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE)
            }
            ActionType.MEDIA_PREV -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
            ActionType.MEDIA_PLAY_PAUSE -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }
            ActionType.MEDIA_NEXT -> {
                sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
            }
            ActionType.TORCH -> {
                toggleTorch()
            }
            ActionType.CAMERA -> {
                openCamera()
            }
        }
    }

    /**
     * Capture d'écran avec masquage temporisé (300 ms) pour ne pas voir la bulle.
     */
    private fun takeScreenshotWithTemporization() {
        // 1. Masquer la bulle et le panneau
        onScreenshotVisibilityToggle(false)

        // 2. Attendre 300 ms puis déclencher la capture
        mainHandler.postDelayed({
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)

            // 3. Réafficher la bulle après la prise de vue
            mainHandler.postDelayed({
                onScreenshotVisibilityToggle(true)
            }, 600)
        }, 300)
    }

    /**
     * Ajustement du volume (avec affichage de la jauge système).
     */
    fun adjustVolume(direction: Int) {
        try {
            audioManager.adjustVolume(direction, AudioManager.FLAG_SHOW_UI)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur adjustVolume", e)
        }
    }

    /**
     * Émission d'événements de touches média (ACTION_DOWN suivi de ACTION_UP).
     */
    private fun sendMediaKeyEvent(keyCode: Int) {
        try {
            val eventDown = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            audioManager.dispatchMediaKeyEvent(eventDown)
            val eventUp = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(eventUp)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur dispatchMediaKeyEvent keyCode=$keyCode", e)
        }
    }

    /**
     * Bascule l'état de la lampe torche.
     */
    private fun toggleTorch() {
        val cameraId = rearCameraIdWithFlash ?: return
        try {
            val newMode = !isTorchOn
            cameraManager.setTorchMode(cameraId, newMode)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur setTorchMode", e)
        }
    }

    /**
     * Lance l'application appareil photo.
     */
    private fun openCamera() {
        try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            service.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lancement caméra", e)
        }
    }

    companion object {
        private const val TAG = "ActionHandler"
    }
}
