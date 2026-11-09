package com.antigravity.rescuebubble

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.antigravity.rescuebubble.databinding.ActivityMainBinding

/**
 * Écran principal de configuration de l'application.
 * Conforme à la section 7 et 8 du brief.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var settingsStore: SettingsStore
    private lateinit var configAdapter: ButtonConfigAdapter
    private val buttonConfigs = mutableListOf<ActionItemConfig>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsStore = SettingsStore(this)

        setupAccessibilityButton()
        setupBatteryOptimizationButton()
        setupBubbleControls()
        setupButtonConfigList()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
        updateBatteryStatus()
    }

    /**
     * Vérifie et affiche le statut d'activation du service d'accessibilité.
     */
    private fun updateServiceStatus() {
        val isEnabled = isAccessibilityServiceEnabled()
        if (isEnabled) {
            binding.ivStatusIcon.setImageResource(R.drawable.ic_check_circle)
            binding.tvStatusTitle.text = getString(R.string.status_active)
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.status_green))
            binding.tvStatusDesc.text = getString(R.string.status_active_desc)
            binding.btnOpenAccessibility.text = "Paramètres d\'accessibilité (Service activé)"
        } else {
            binding.ivStatusIcon.setImageResource(R.drawable.ic_error_circle)
            binding.tvStatusTitle.text = getString(R.string.status_inactive)
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.status_red))
            binding.tvStatusDesc.text = getString(R.string.status_inactive_desc)
            binding.btnOpenAccessibility.text = getString(R.string.btn_open_accessibility)
        }
    }

    /**
     * Vérifie si le service d'accessibilité est actif dans les paramètres système.
     */
    private fun isAccessibilityServiceEnabled(): Boolean {
        if (BubbleAccessibilityService.isRunning()) return true

        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expectedServiceName = "${packageName}/${BubbleAccessibilityService::class.java.canonicalName}"

        for (service in enabledServices) {
            val serviceInfo = service.resolveInfo.serviceInfo
            val serviceFullName = "${serviceInfo.packageName}/${serviceInfo.name}"
            if (serviceFullName.equals(expectedServiceName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    /**
     * Ouvre les réglages système d'accessibilité.
     */
    private fun setupAccessibilityButton() {
        binding.btnOpenAccessibility.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    /**
     * Gestion de l'exemption d'optimisation de batterie.
     */
    @SuppressLint("BatteryLife")
    private fun setupBatteryOptimizationButton() {
        binding.btnBatteryOptimization.setOnClickListener {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    startActivity(fallbackIntent)
                }
            } else {
                Toast.makeText(this, "L'optimisation batterie est déjà désactivée.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateBatteryStatus() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (powerManager.isIgnoringBatteryOptimizations(packageName)) {
            binding.btnBatteryOptimization.text = "Optimisation de batterie désactivée (OK)"
            binding.btnBatteryOptimization.isEnabled = false
            binding.btnBatteryOptimization.alpha = 0.6f
        } else {
            binding.btnBatteryOptimization.text = getString(R.string.btn_battery_optimization)
            binding.btnBatteryOptimization.isEnabled = true
            binding.btnBatteryOptimization.alpha = 1.0f
        }
    }

    /**
     * Réglages de la taille, opacité, haptique et fermeture automatique.
     */
    private fun setupBubbleControls() {
        // Taille de la bulle (48 à 56 dp)
        val currentSize = settingsStore.bubbleSizeDp
        binding.sbBubbleSize.progress = (currentSize - 48).coerceIn(0, 8)
        binding.tvBubbleSize.text = getString(R.string.bubble_size_label, currentSize)

        binding.sbBubbleSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val newSize = 48 + progress
                    settingsStore.bubbleSizeDp = newSize
                    binding.tvBubbleSize.text = getString(R.string.bubble_size_label, newSize)
                    notifySettingsUpdated()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Opacité au repos (10% à 100%)
        val currentOpacityPercent = (settingsStore.idleOpacity * 100).toInt()
        binding.sbBubbleOpacity.progress = (currentOpacityPercent - 10).coerceIn(0, 90)
        binding.tvBubbleOpacity.text = getString(R.string.bubble_opacity_label, currentOpacityPercent)

        binding.sbBubbleOpacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val percent = 10 + progress
                    settingsStore.idleOpacity = percent / 100f
                    binding.tvBubbleOpacity.text = getString(R.string.bubble_opacity_label, percent)
                    notifySettingsUpdated()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Retour haptique
        binding.swHaptic.isChecked = settingsStore.isHapticEnabled
        binding.swHaptic.setOnCheckedChangeListener { _, isChecked ->
            settingsStore.isHapticEnabled = isChecked
            notifySettingsUpdated()
        }

        // Auto-fermeture
        binding.swAutoClose.isChecked = settingsStore.isAutoClosePanelEnabled
        binding.swAutoClose.setOnCheckedChangeListener { _, isChecked ->
            settingsStore.isAutoClosePanelEnabled = isChecked
            notifySettingsUpdated()
        }
    }

    /**
     * Initialisation de la liste des boutons personnalisables.
     */
    private fun setupButtonConfigList() {
        buttonConfigs.clear()
        buttonConfigs.addAll(settingsStore.loadButtonConfigs())

        configAdapter = ButtonConfigAdapter(this, buttonConfigs) {
            settingsStore.saveButtonConfigs(buttonConfigs)
            notifySettingsUpdated()
        }

        binding.rvButtonConfig.layoutManager = LinearLayoutManager(this)
        binding.rvButtonConfig.adapter = configAdapter

        binding.btnResetDefaults.setOnClickListener {
            settingsStore.resetToDefaults()
            buttonConfigs.clear()
            buttonConfigs.addAll(ActionType.defaultList())
            configAdapter.notifyDataSetChanged()
            setupBubbleControls()
            notifySettingsUpdated()
            Toast.makeText(this, "Réglages réinitialisés aux valeurs par défaut", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Envoie une notification broadcast pour que le service mette à jour la bulle en direct.
     */
    private fun notifySettingsUpdated() {
        val intent = Intent(BubbleAccessibilityService.ACTION_RELOAD_SETTINGS)
        intent.setPackage(packageName)
        sendBroadcast(intent)
    }
}
