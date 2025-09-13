package com.snessiri.diary.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.snessiri.diary.R
import com.snessiri.diary.data.Session
import com.snessiri.diary.databinding.ItemDayHeaderBinding
import com.snessiri.diary.databinding.ItemSessionBinding
import java.text.SimpleDateFormat
import java.util.*

sealed class GroupRow {
    data class DayHeader(val dayStartMillis: Long) : GroupRow()
    data class SessionItem(val session: Session) : GroupRow()
}

class GroupedSessionAdapter(
    private val onClick: (Session) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }

    private val rows = mutableListOf<GroupRow>()

    // تنسيق اسم اليوم باللغة العربية
    private val dayNameFormat = SimpleDateFormat("EEEE", Locale("ar"))
    // تنسيق اسم الشهر باللغة العربية
    private val monthNameFormat = SimpleDateFormat("MMMM", Locale("ar"))
    // تنسيق اليوم والسنة بالأرقام الإنجليزية
    private val dayAndYearFormat = SimpleDateFormat("d yyyy", Locale.US)
    private val dateChipFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun submit(newRows: List<GroupRow>) {
        rows.clear()
        rows.addAll(newRows)
        notifyDataSetChanged()
    }

    fun getAt(pos: Int) = rows[pos]

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int =
        when (rows[position]) {
            is GroupRow.DayHeader -> TYPE_HEADER
            is GroupRow.SessionItem -> TYPE_ITEM
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            val b = ItemDayHeaderBinding.inflate(inf, parent, false)
            HeaderVH(b)
        } else {
            val b = ItemSessionBinding.inflate(inf, parent, false)
            ItemVH(b)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is GroupRow.DayHeader -> {
                val date = Date(row.dayStartMillis)
                val dayName = dayNameFormat.format(date)
                val monthName = monthNameFormat.format(date)
                val dayAndYear = dayAndYearFormat.format(date)

                // دمج الأجزاء لإنشاء السلسلة النصية المطلوبة
                val formattedDate = "$dayName، ${dayAndYear.split(" ")[0]} $monthName ${dayAndYear.split(" ")[1]}"
                (holder as HeaderVH).bind(formattedDate)
            }
            is GroupRow.SessionItem -> (holder as ItemVH).bind(row.session, dateChipFormat, onClick)
        }
    }

    class HeaderVH(private val b: ItemDayHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(formattedDate: String) {
            b.tvDay.text = formattedDate
        }
    }

    class ItemVH(val b: ItemSessionBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(s: Session, dateFmt: SimpleDateFormat, onClick: (Session) -> Unit) {
            val date = dateFmt.format(Date(s.dateMillis))

            // ✅ تعبئة البيانات في TextViews
            b.tvHeader.text = "- ${s.subject} : ${s.level} • ${s.stream} • ${s.className}"
            b.tvUnitTitle.text = "- ${s.unit}"
            b.tvSituationTitle.text = "- ${s.situation}"
            b.tvActivity.text = "- ${s.activity.ifBlank { "—" }}"
            b.chipDate.text = date
            b.chipTime.text = s.timeSlot

            val isNormal = s.status == itemView.context.getString(R.string.status_normal)
            val visibility = if (isNormal) View.VISIBLE else View.GONE
            val absenceVisibility = if (!isNormal) View.VISIBLE else View.GONE

            b.tvUnitTitle.visibility = visibility
            b.tvSituationTitle.visibility = visibility
            b.tvActivity.visibility = visibility

            b.tvAbsenceStatus.visibility = absenceVisibility
            if (!isNormal) {
                b.tvAbsenceStatus.text = s.status
            }

            itemView.setOnClickListener { onClick(s) }
        }
    }
}