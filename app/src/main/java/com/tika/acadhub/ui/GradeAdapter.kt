package com.tika.acadhub.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.tika.acadhub.R
import com.tika.acadhub.databinding.ItemGradeBinding
import com.tika.acadhub.databinding.ItemGradeOverallBinding
import com.tika.acadhub.databinding.ItemGradeSectionBinding
import com.tika.acadhub.jwxt.Grade
import com.tika.acadhub.jwxt.GradeStats
import com.tika.acadhub.jwxt.TermGrades
import com.tika.acadhub.jwxt.groupByTerm

/**
 * 成绩列表：总体统计卡 + 各学期（标题 + 小计 + 课程条）平铺成一条列表。
 * 首行是总体卡，随后每个学期先一行标题，再该学期的成绩条。
 */
class GradeAdapter(
    grades: List<Grade>,
    private val onGradeClick: (Grade) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed class Row {
        data class Overall(val stats: GradeStats) : Row()
        data class Section(val term: TermGrades) : Row()
        data class Item(val grade: Grade) : Row()
    }

    private val rows: List<Row> = buildList {
        add(Row.Overall(GradeStats.of(grades)))
        for (t in groupByTerm(grades)) {
            add(Row.Section(t))
            for (g in t.grades) add(Row.Item(g))
        }
    }

    class OverallVH(val binding: ItemGradeOverallBinding) : RecyclerView.ViewHolder(binding.root)
    class SectionVH(val binding: ItemGradeSectionBinding) : RecyclerView.ViewHolder(binding.root)
    class ItemVH(val binding: ItemGradeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is Row.Overall -> TYPE_OVERALL
        is Row.Section -> TYPE_SECTION
        is Row.Item -> TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_OVERALL -> OverallVH(ItemGradeOverallBinding.inflate(inflater, parent, false))
            TYPE_SECTION -> SectionVH(ItemGradeSectionBinding.inflate(inflater, parent, false))
            else -> ItemVH(ItemGradeBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Overall -> bindOverall(holder as OverallVH, row.stats)
            is Row.Section -> bindSection(holder as SectionVH, row.term)
            is Row.Item -> bindItem(holder as ItemVH, row.grade)
        }
    }

    private fun bindOverall(holder: OverallVH, s: GradeStats) {
        with(holder.binding) {
            gpa.text = fmt2(s.avgGradePoint)
            avg.text = fmt1(s.avgScore)
            credit.text = trim(s.totalCredit)
            count.text = s.courseCount.toString()
        }
    }

    private fun bindSection(holder: SectionVH, t: TermGrades) {
        val s = t.stats
        holder.binding.term.text = t.term
        holder.binding.summary.text =
            "绩点 ${fmt2(s.avgGradePoint)}  均分 ${fmt1(s.avgScore)}  ${trim(s.totalCredit)} 学分"
    }

    private fun bindItem(holder: ItemVH, g: Grade) {
        with(holder.binding) {
            name.text = g.courseName
            detail.text = buildString {
                append(g.courseType).append(" · ").append(trim(g.credit)).append("学分")
                g.gradePoint?.let { append(" · 绩点").append(it) }
            }
            score.text = g.score
            val numeric = g.numericScore
            val pass = numeric == null || numeric >= 60
            val color = if (pass) R.color.score_pass else R.color.score_fail
            score.setTextColor(ContextCompat.getColor(root.context, color))
            if (g.hasDetail) {
                root.isClickable = true
                root.setOnClickListener { onGradeClick(g) }
            } else {
                root.isClickable = false
                root.setOnClickListener(null)
            }
        }
    }

    override fun getItemCount(): Int = rows.size

    private fun fmt1(v: Double) = String.format("%.1f", v)
    private fun fmt2(v: Double) = String.format("%.2f", v)

    /** 学分去尾零：3.0 -> "3"，1.5 -> "1.5"。 */
    private fun trim(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

    companion object {
        private const val TYPE_OVERALL = 0
        private const val TYPE_SECTION = 1
        private const val TYPE_ITEM = 2
    }
}
