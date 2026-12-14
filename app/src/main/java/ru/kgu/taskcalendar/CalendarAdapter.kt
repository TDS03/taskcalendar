package ru.kgu.taskcalendar

import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.time.LocalDate

// Одна клетка сетки. date = null означает пустую клетку перед 1-м числом
data class DayCell(
    val date: LocalDate?,
    val hasTasks: Boolean,
    val isSelected: Boolean,
    val isToday: Boolean
)

class CalendarAdapter(
    private val onDayClick: (LocalDate) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    private var cells: List<DayCell> = emptyList()

    class DayViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNumber: TextView = view.findViewById(R.id.tvDayNumber)
        val dot: View = view.findViewById(R.id.viewDot)
        val normalTextColor: Int = tvNumber.currentTextColor // обычный цвет текста из темы
    }

    fun setCells(newCells: List<DayCell>) {
        cells = newCells
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_day, parent, false)
        return DayViewHolder(view)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val cell = cells[position]
        val day = cell.date

        // Пустая клетка: ничего не показываем и на нажатия не реагируем
        if (day == null) {
            holder.tvNumber.text = ""
            holder.tvNumber.setBackgroundResource(0)
            holder.dot.visibility = View.INVISIBLE
            holder.itemView.setOnClickListener(null)
            holder.itemView.isClickable = false
            return
        }

        holder.tvNumber.text = day.dayOfMonth.toString()
        holder.tvNumber.setTypeface(null, if (cell.isToday) Typeface.BOLD else Typeface.NORMAL)

        if (cell.isSelected) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_day_selected)
            holder.tvNumber.setTextColor(Color.WHITE)
        } else {
            holder.tvNumber.setBackgroundResource(0)
            holder.tvNumber.setTextColor(holder.normalTextColor)
        }

        holder.dot.visibility = if (cell.hasTasks) View.VISIBLE else View.INVISIBLE
        holder.itemView.setOnClickListener { onDayClick(day) }
    }

    override fun getItemCount(): Int = cells.size
}