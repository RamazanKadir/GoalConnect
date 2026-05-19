package com.example.goalconnect

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class MatchesAdapter(
    private val items: MutableList<Match>,
    private val showJoinButton: Boolean = true,
    private val onOpenDetails: ((Match) -> Unit)? = null
) : RecyclerView.Adapter<MatchesAdapter.VH>() {

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val tvFormat: TextView = itemView.findViewById(R.id.tvFormat)
        val tvPlayers: TextView = itemView.findViewById(R.id.tvPlayers)
        val btnJoin: MaterialButton = itemView.findViewById(R.id.btnJoin)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_match, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val match = items[position]

        holder.tvTime.text = match.time
        holder.tvDate.text = match.dateChip
        holder.tvPrice.text = match.price
        holder.tvLocation.text = match.location
        holder.tvFormat.text = match.format
        holder.tvPlayers.text = "👥 ${match.currentPlayers} из ${match.maxPlayers}"

        holder.itemView.setOnClickListener {
            onOpenDetails?.invoke(match)
        }

        if (!showJoinButton) {
            holder.btnJoin.visibility = View.GONE
            return
        } else {
            holder.btnJoin.visibility = View.VISIBLE
        }

        val alreadyJoined = isCurrentUserInMatch(match)
        val hasSeat = match.currentPlayers < match.maxPlayers

        holder.btnJoin.isEnabled = true

        when {
            alreadyJoined -> {
                holder.btnJoin.text = "Ойыннан шығу"
                holder.btnJoin.setBackgroundColor(Color.parseColor("#E53935"))
            }

            hasSeat -> {
                holder.btnJoin.text = "Қосылу"
                holder.btnJoin.setBackgroundColor(Color.parseColor("#FFC107"))
            }

            else -> {
                holder.btnJoin.text = "Орын жоқ"
                holder.btnJoin.setBackgroundColor(Color.parseColor("#E53935"))
            }
        }

        holder.btnJoin.setOnClickListener {
            onOpenDetails?.invoke(match)
        }
    }

    private fun isCurrentUserInMatch(match: Match): Boolean {
        val email = UserProfileRepository.email.trim().lowercase()
        val fullName = UserProfileRepository.fullName.trim().lowercase()

        if (email.isEmpty() && fullName.isEmpty()) return false

        return match.teamPlayers.any { team ->
            team.any { player ->
                val p = player.trim().lowercase()

                val foundByEmail = email.isNotEmpty() && p.contains(email)
                val foundByName = fullName.isNotEmpty() && p.contains(fullName)

                foundByEmail || foundByName
            }
        }
    }
}