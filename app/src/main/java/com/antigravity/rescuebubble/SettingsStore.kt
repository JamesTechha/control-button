package com.antigravity.rescuebubble

import android.content.Context
import android.content.SharedPreferences

/**
 * Gestionnaire de stockage des préférences utilisateur via SharedPreferences.
 * Sauvegarde la position de la bulle, l'opacité, la taille, le retour haptique
 * et la liste ordonnée des boutons activés.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "rescue_bubble_settings"

        private const val KEY_BUBBLE_SIZE_DP = "bubble_size_dp"
        private const val DEFAULT_BUBBLE_SIZE_DP = 52 // Plage 48 à 56 dp

        private const val KEY_IDLE_OPACITY = "idle_opacity"
        private const val DEFAULT_IDLE_OPACITY = 0.40f // 40%

        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val DEFAULT_HAPTIC_ENABLED = true

        private const val KEY_AUTO_CLOSE_PANEL = "auto_close_panel"
        private const val DEFAULT_AUTO_CLOSE_PANEL = true

        private const val KEY_POS_X = "bubble_pos_x"
        private const val KEY_POS_Y = "bubble_pos_y"
        private const val KEY_IS_RIGHT_SIDE = "bubble_is_right_side"

        private const val KEY_BUTTON_CONFIG_SERIALIZED = "button_config_serialized"
    }

    var bubbleSizeDp: Int
        get() = prefs.getInt(KEY_BUBBLE_SIZE_DP, DEFAULT_BUBBLE_SIZE_DP)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_SIZE_DP, value).apply()

    var idleOpacity: Float
        get() = prefs.getFloat(KEY_IDLE_OPACITY, DEFAULT_IDLE_OPACITY)
        set(value) = prefs.edit().putFloat(KEY_IDLE_OPACITY, value).apply()

    var isHapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_ENABLED, DEFAULT_HAPTIC_ENABLED)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, value).apply()

    var isAutoClosePanelEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CLOSE_PANEL, DEFAULT_AUTO_CLOSE_PANEL)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CLOSE_PANEL, value).apply()

    var bubblePosX: Int
        get() = prefs.getInt(KEY_POS_X, 0)
        set(value) = prefs.edit().putInt(KEY_POS_X, value).apply()

    var bubblePosY: Int
        get() = prefs.getInt(KEY_POS_Y, 400)
        set(value) = prefs.edit().putInt(KEY_POS_Y, value).apply()

    var isBubbleOnRightSide: Boolean
        get() = prefs.getBoolean(KEY_IS_RIGHT_SIDE, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_RIGHT_SIDE, value).apply()

    /**
     * Sauvegarde la position de la bulle après déplacement.
     */
    fun saveBubblePosition(x: Int, y: Int, isRight: Boolean) {
        prefs.edit()
            .putInt(KEY_POS_X, x)
            .putInt(KEY_POS_Y, y)
            .putBoolean(KEY_IS_RIGHT_SIDE, isRight)
            .apply()
    }

    /**
     * Charge la configuration de la liste ordonnée des boutons.
     * Si aucune sauvegarde n'existe, retourne la liste complète par défaut.
     */
    fun loadButtonConfigs(): List<ActionItemConfig> {
        val serialized = prefs.getString(KEY_BUTTON_CONFIG_SERIALIZED, null)
        if (serialized.isNullOrEmpty()) {
            return ActionType.defaultList()
        }

        val result = mutableListOf<ActionItemConfig>()
        val entries = serialized.split(";")
        for (entry in entries) {
            val parts = entry.split(":")
            if (parts.size == 2) {
                val action = ActionType.fromId(parts[0])
                val enabled = parts[1].toBoolean()
                if (action != null) {
                    result.add(ActionItemConfig(action, enabled))
                }
            }
        }

        // Ajouter les éventuelles nouvelles actions qui ne seraient pas encore dans les prefs
        for (action in ActionType.values()) {
            if (result.none { it.actionType == action }) {
                result.add(ActionItemConfig(action, enabled = true))
            }
        }

        return result
    }

    /**
     * Sauvegarde la liste ordonnée des boutons et leur statut (activé / désactivé).
     */
    fun saveButtonConfigs(configs: List<ActionItemConfig>) {
        val serialized = configs.joinToString(";") { "${it.actionType.id}:${it.enabled}" }
        prefs.edit().putString(KEY_BUTTON_CONFIG_SERIALIZED, serialized).apply()
    }

    /**
     * Réinitialise les réglages des boutons aux valeurs par défaut.
     */
    fun resetToDefaults() {
        prefs.edit()
            .putInt(KEY_BUBBLE_SIZE_DP, DEFAULT_BUBBLE_SIZE_DP)
            .putFloat(KEY_IDLE_OPACITY, DEFAULT_IDLE_OPACITY)
            .putBoolean(KEY_HAPTIC_ENABLED, DEFAULT_HAPTIC_ENABLED)
            .putBoolean(KEY_AUTO_CLOSE_PANEL, DEFAULT_AUTO_CLOSE_PANEL)
            .putString(KEY_BUTTON_CONFIG_SERIALIZED, null)
            .apply()
    }
}
