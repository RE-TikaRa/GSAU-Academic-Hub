package com.tika.acadhub.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.tika.acadhub.databinding.ItemExamBinding
import com.tika.acadhub.jwxt.Exam

/** 考试列表：按考试顺序自编号"第 N 场"。 */
class ExamAdapter(private val items: List<Exam>) :
    RecyclerView.Adapter<ExamAdapter.VH>() {

    class VH(val binding: ItemExamBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemExamBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val exam = items[position]
        with(holder.binding) {
            name.text = exam.courseName
            index.text = "第${position + 1}场"
            time.text = "🕘 ${exam.time}"
            location.text = "📍 ${exam.location}"
            location.visibility = if (exam.location.isEmpty()) View.GONE else View.VISIBLE
            if (exam.seat.isEmpty()) {
                seat.visibility = View.GONE
            } else {
                seat.visibility = View.VISIBLE
                seat.text = "座位 ${exam.seat}"
            }
        }
    }

    override fun getItemCount(): Int = items.size
}
