package com.example.goalconnect

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class FixturesAdapter(
    private val items: MutableList<FixtureUi>,
    private val onJoinClick: (FixtureUi) -> Unit
) : RecyclerView.Adapter<FixturesAdapter.VH>() {

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvInfo: TextView = itemView.findViewById(R.id.tvInfo)
        val btnJoin: Button = itemView.findViewById(R.id.btnJoin)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_fixture, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val m = item.match

        holder.tvTitle.text = "${m.format} • ${m.location}"

        holder.tvInfo.text =
            "${m.dateChip} ${m.time} • ${m.currentPlayers}/${m.maxPlayers} • ${m.price}"

        if (item.joined) {
            holder.btnJoin.visibility = View.GONE
        } else {
            holder.btnJoin.visibility = View.VISIBLE
            holder.btnJoin.text = "Ойынға тіркеліңіз"
            holder.btnJoin.setOnClickListener { onJoinClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<FixtureUi>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}