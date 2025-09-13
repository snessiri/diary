package com.snessiri.diary.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.snessiri.diary.data.Session
import com.snessiri.diary.databinding.ItemSessionBinding
import java.text.SimpleDateFormat
import java.util.*

class SessionAdapter(
    private val onClick: (Session) -> Unit
) : ListAdapter<Session, SessionAdapter.VH>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Session>() {
            override fun areItemsTheSame(oldItem: Session, newItem: Session) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Session, newItem: Session) = oldItem == newItem
        }
    }

    class VH(val b: ItemSessionBinding) : RecyclerView.ViewHolder(b.root)

    private val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun hourToSlot(h: Int, m: Int): String {
        val endH = (h + 1) % 24
        return "%02d:%02d - %02d:%02d".format(h, m, endH, m)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val s = getItem(position)
        val date = df.format(Date(s.dateMillis))

        // Bind data to the new TextViews
        holder.b.tvHeader.text = "- ${s.subject} : ${s.level} • ${s.stream} • ${s.className}"
        holder.b.tvUnitTitle.text = "- ${s.unit}"
        holder.b.tvSituationTitle.text = "- ${s.situation}"
        holder.b.tvActivity.text = "- ${s.activity.ifBlank { "—" }}"

        // Update the Chips at the bottom
        holder.b.chipDate.text = date
        holder.b.chipTime.text = s.timeSlot

        holder.itemView.setOnClickListener { onClick(s) }
    }

    fun getAt(pos: Int) = getItem(pos)
}
