package com.shakelab.app.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.shakelab.app.databinding.ItemShakeLogBinding
import com.shakelab.app.model.InputSource
import com.shakelab.app.model.ShakeEvent
import java.util.Locale

class ShakeLogAdapter :
    ListAdapter<ShakeEvent, ShakeLogAdapter.LogViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val binding = ItemShakeLogBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class LogViewHolder(private val binding: ItemShakeLogBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(event: ShakeEvent) {
            binding.tvIndex.text = "#${event.id}"
            binding.tvTimestamp.text = event.timestampFormatted
            binding.tvGForce.text = String.format(Locale.US, "%.2f G", event.gForce)
            binding.tvSource.text = event.source.label

            val badgeColor = if (event.source == InputSource.HARDWARE) {
                Color.parseColor("#00C853")
            } else {
                Color.parseColor("#FFAB00")
            }
            binding.tvSource.setTextColor(badgeColor)
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ShakeEvent>() {
        override fun areItemsTheSame(oldItem: ShakeEvent, newItem: ShakeEvent) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ShakeEvent, newItem: ShakeEvent) =
            oldItem == newItem
    }
}
