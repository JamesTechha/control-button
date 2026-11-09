package com.antigravity.rescuebubble

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * Représente l'ensemble des actions disponibles dans le panneau de secours.
 * Conforme à la section 6 du brief.
 */
enum class ActionType(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val isVolumeAction: Boolean = false
) {
    HOME(
        id = "HOME",
        labelRes = R.string.action_home,
        iconRes = R.drawable.ic_home
    ),
    BACK(
        id = "BACK",
        labelRes = R.string.action_back,
        iconRes = R.drawable.ic_back
    ),
    RECENTS(
        id = "RECENTS",
        labelRes = R.string.action_recents,
        iconRes = R.drawable.ic_recents
    ),
    NOTIFICATIONS(
        id = "NOTIFICATIONS",
        labelRes = R.string.action_notifications,
        iconRes = R.drawable.ic_notifications
    ),
    QUICK_SETTINGS(
        id = "QUICK_SETTINGS",
        labelRes = R.string.action_quick_settings,
        iconRes = R.drawable.ic_quick_settings
    ),
    POWER_DIALOG(
        id = "POWER_DIALOG",
        labelRes = R.string.action_power_dialog,
        iconRes = R.drawable.ic_power
    ),
    RESTART(
        id = "RESTART",
        labelRes = R.string.action_restart,
        iconRes = R.drawable.ic_restart
    ),
    LOCK_SCREEN(
        id = "LOCK_SCREEN",
        labelRes = R.string.action_lock_screen,
        iconRes = R.drawable.ic_lock
    ),
    SCREENSHOT(
        id = "SCREENSHOT",
        labelRes = R.string.action_screenshot,
        iconRes = R.drawable.ic_screenshot
    ),
    VOLUME_UP(
        id = "VOLUME_UP",
        labelRes = R.string.action_volume_up,
        iconRes = R.drawable.ic_volume_up,
        isVolumeAction = true
    ),
    VOLUME_DOWN(
        id = "VOLUME_DOWN",
        labelRes = R.string.action_volume_down,
        iconRes = R.drawable.ic_volume_down,
        isVolumeAction = true
    ),
    VOLUME_MUTE(
        id = "VOLUME_MUTE",
        labelRes = R.string.action_volume_mute,
        iconRes = R.drawable.ic_volume_mute
    ),
    MEDIA_PREV(
        id = "MEDIA_PREV",
        labelRes = R.string.action_media_prev,
        iconRes = R.drawable.ic_media_prev
    ),
    MEDIA_PLAY_PAUSE(
        id = "MEDIA_PLAY_PAUSE",
        labelRes = R.string.action_media_play_pause,
        iconRes = R.drawable.ic_media_play_pause
    ),
    MEDIA_NEXT(
        id = "MEDIA_NEXT",
        labelRes = R.string.action_media_next,
        iconRes = R.drawable.ic_media_next
    ),
    TORCH(
        id = "TORCH",
        labelRes = R.string.action_torch,
        iconRes = R.drawable.ic_torch_off
    ),
    CAMERA(
        id = "CAMERA",
        labelRes = R.string.action_camera,
        iconRes = R.drawable.ic_camera
    );

    companion object {
        fun fromId(id: String): ActionType? {
            return values().firstOrNull { it.id == id }
        }

        fun defaultList(): List<ActionItemConfig> {
            return values().map { ActionItemConfig(it, enabled = true) }
        }
    }
}

/**
 * Modèle de configuration pour l'état d'activation d'un bouton.
 */
data class ActionItemConfig(
    val actionType: ActionType,
    var enabled: Boolean
)
