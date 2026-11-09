package com.antigravity.rescuebubble

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * Adaptateur permettant à l'utilisateur de cocher/décocher les boutons et de modifier leur ordre d'affichage.
 */
class ButtonConfigAdapter(
    private val context: Context,
    private val items: MutableList<ActionItemConfig>,
    private val onConfigChanged: () -> Unit
) : RecyclerView.Adapter<ButtonConfigAdapter.ConfigViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConfigViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_button_config, parent, false)
        return ConfigViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConfigViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item, position)
    }

    override fun getItemCount(): Int = items.size

    fun moveItem(fromPosition: Int, toPosition: Int) {
        if (fromPosition in items.indices && toPosition in items.indices) {
            val movedItem = items.removeAt(fromPosition)
            items.add(toPosition, movedItem)
            notifyItemMoved(fromPosition, toPosition)
            notifyItemChanged(fromPosition)
            notifyItemChanged(toPosition)
            onConfigChanged()
        }
    }

    inner class ConfigViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cbEnabled: CheckBox = itemView.findViewById(R.id.cbEnabled)
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)
        private val tvLabel: TextView = itemView.findViewById(R.id.tvLabel)
        private val btnMoveUp: ImageButton = itemView.findViewById(R.id.btnMoveUp)
        private val btnMoveDown: ImageButton = itemView.findViewById(R.id.btnMoveDown)

        fun bind(item: ActionItemConfig, position: Int) {
            tvLabel.setText(item.actionType.labelRes)
            ivIcon.setImageResource(item.actionType.iconRes)

            cbEnabled.setOnCheckedChangeListener(null)
            cbEnabled.isChecked = item.enabled
            cbEnabled.setOnCheckedChangeListener { _, isChecked ->
                item.enabled = isChecked
                onConfigChanged()
            }

            btnMoveUp.isEnabled = position > 0
            btnMoveUp.alpha = if (position > 0) 1.0f else 0.3f
            btnMoveUp.setOnClickListener {
                if (position > 0) {
                    moveItem(position, position - 1)
                }
            }

            btnMoveDown.isEnabled = position < items.size - 1
            btnMoveDown.alpha = if (position < items.size - 1) 1.0f else 0.3f
            btnMoveDown.setOnClickListener {
                if (position < items.size - 1) {
                    moveItem(position, position + 1)
                }
            }
        }
    }
}
