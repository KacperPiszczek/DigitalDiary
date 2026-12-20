package com.example.digitaldiary.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.digitaldiary.R
import com.example.digitaldiary.model.Entry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EntryAdapter(
    private val entries: List<Entry>,
    private val onEntryClick: (Entry) -> Unit
) : RecyclerView.Adapter<EntryAdapter.EntryViewHolder>() {

    class EntryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val title: TextView = itemView.findViewById(R.id.tvEntryTitle)
        val text: TextView = itemView.findViewById(R.id.tvEntryText)
        val date: TextView = itemView.findViewById(R.id.tvEntryDate)
        val location: TextView = itemView.findViewById(R.id.tvEntryLocation)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_entry, parent, false)

        return EntryViewHolder(view)
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {

        val entry = entries[position]

        holder.title.text = entry.title
        holder.text.text = entry.text

        val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        holder.date.text = formatter.format(Date(entry.createdAt))

        if (entry.placeName != null) {
            holder.location.visibility = View.VISIBLE
            holder.location.text = entry.placeName
        } else {
            holder.location.visibility = View.GONE
        }
        holder.itemView.setOnClickListener {
            onEntryClick(entry)
        }
    }

    override fun getItemCount(): Int {
        return entries.size
    }
}
