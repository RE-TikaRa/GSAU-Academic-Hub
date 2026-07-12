package com.tika.acadhub.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.tika.acadhub.R
import com.tika.acadhub.databinding.ItemRankingBinding
import com.tika.acadhub.jwxt.Ranking

/** 排名列表：一行一学期，展示专业与班级排名。 */
class RankingAdapter(private val items: List<Ranking>) :
    RecyclerView.Adapter<RankingAdapter.VH>() {

    class VH(val binding: ItemRankingBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemRankingBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        val ctx = holder.binding.root.context
        with(holder.binding) {
            name.text = r.gradeLabel
            index.text = r.yearDisplay
            major.text = ctx.getString(R.string.ranking_major, r.majorRank, r.majorTotal)
            clazz.text = ctx.getString(R.string.ranking_class, r.classRank, r.classTotal)
        }
    }

    override fun getItemCount(): Int = items.size
}
