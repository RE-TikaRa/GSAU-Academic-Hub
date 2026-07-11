package com.tika.acadhub.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.tika.acadhub.databinding.ItemWeekBinding

/** 底部周次条：横向排 1..[maxWeek]，选中态高亮，点击切换。 */
class WeekBarAdapter(
    private val maxWeek: Int,
    private var selected: Int,
    private val onPick: (Int) -> Unit,
) : RecyclerView.Adapter<WeekBarAdapter.VH>() {

    class VH(val binding: ItemWeekBinding) : RecyclerView.ViewHolder(binding.root)

    fun select(week: Int) {
        val old = selected
        selected = week
        notifyItemChanged(old - 1)
        notifyItemChanged(week - 1)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemWeekBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val week = position + 1
        holder.binding.label.text = week.toString()
        holder.binding.label.isSelected = week == selected
        holder.binding.root.setOnClickListener { onPick(week) }
    }

    override fun getItemCount(): Int = maxWeek
}
