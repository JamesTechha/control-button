package com.antigravity.rescuebubble.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.antigravity.rescuebubble.ActionType
import com.antigravity.rescuebubble.R

/**
 * Adaptateur de la grille de boutons (4 colonnes) affichée dans le panneau flottant.
 * Gère l'accessibilité, le retour haptique, et la répétition en appui long sur le volume.
 */
class ControlButtonAdapter(
    private val context: Context,
    private var actions: List<ActionType>,
    private val isHapticEnabled: () -> Boolean,
    private val isTorchOn: () -> Boolean,
    private val onActionTriggered: (action: ActionType, isRepeat: Boolean) -> Unit
) : RecyclerView.Adapter<ControlButtonAdapter.ButtonViewHolder>() {

    private val handler = Handler(Looper.getMainLooper())

    fun updateActions(newActions: List<ActionType>) {
        this.actions = newActions
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ButtonViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_control_button, parent, false)
        return ButtonViewHolder(view)
    }

    override fun onBindViewHolder(holder: ButtonViewHolder, position: Int) {
        val action = actions[position]
        holder.bind(action)
    }

    override fun getItemCount(): Int = actions.size

    inner class ButtonViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val btnContainer: View = itemView.findViewById(R.id.btnContainer)
        private val btnIcon: ImageView = itemView.findViewById(R.id.btnIcon)
        private val btnLabel: TextView = itemView.findViewById(R.id.btnLabel)

        private var repeatRunnable: Runnable? = null

        @SuppressLint("ClickableViewAccessibility")
        fun bind(action: ActionType) {
            val labelText = context.getString(action.labelRes)
            btnLabel.text = labelText
            btnContainer.contentDescription = labelText

            // Icône spécifique selon l'état de la lampe torche
            if (action == ActionType.TORCH) {
                if (isTorchOn()) {
                    btnIcon.setImageResource(R.drawable.ic_torch_on)
                    btnIcon.setColorFilter(ContextCompat.getColor(context, R.color.torch_on_tint))
                } else {
                    btnIcon.setImageResource(R.drawable.ic_torch_off)
                    btnIcon.clearColorFilter()
                }
            } else {
                btnIcon.setImageResource(action.iconRes)
                btnIcon.clearColorFilter()
            }

            // Gestion des appuis longs avec répétition (spécifique aux boutons volume)
            if (action.isVolumeAction) {
                btnContainer.setOnClickListener(null)
                btnContainer.setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            triggerHaptic(v)
                            onActionTriggered(action, false)

                            // Planifier la répétition toutes les 150 ms après 350 ms d'appui
                            stopRepeat()
                            val runnable = object : Runnable {
                                override fun run() {
                                    triggerHaptic(v)
                                    onActionTriggered(action, true)
                                    handler.postDelayed(this, 150)
                                }
                            }
                            repeatRunnable = runnable
                            handler.postDelayed(runnable, 350)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            stopRepeat()
                            v.performClick()
                            true
                        }
                        else -> false
                    }
                }
            } else {
                btnContainer.setOnTouchListener(null)
                btnContainer.setOnClickListener { v ->
                    triggerHaptic(v)
                    onActionTriggered(action, false)
                }
            }
        }

        private fun stopRepeat() {
            repeatRunnable?.let { handler.removeCallbacks(it) }
            repeatRunnable = null
        }

        private fun triggerHaptic(view: View) {
            if (isHapticEnabled()) {
                view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
                )
            }
        }
    }
}
