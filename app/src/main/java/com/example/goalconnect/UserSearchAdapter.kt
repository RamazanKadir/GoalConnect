package com.example.goalconnect

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView

class UserSearchAdapter(
    private val users: MutableList<ChatUser>,
    private val onClick: (ChatUser) -> Unit
) : RecyclerView.Adapter<UserSearchAdapter.VH>() {

    class VH(val card: MaterialCardView) : RecyclerView.ViewHolder(card) {
        val root: LinearLayout = card.getChildAt(0) as LinearLayout
        val avatarCard: MaterialCardView = root.getChildAt(0) as MaterialCardView
        val avatarImage: ImageView = avatarCard.getChildAt(0) as ImageView
        val textBox: LinearLayout = root.getChildAt(1) as LinearLayout
        val tvName: TextView = textBox.getChildAt(0) as TextView
        val tvLastMessage: TextView = textBox.getChildAt(1) as TextView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val card = MaterialCardView(parent.context).apply {
            radius = 42f
            cardElevation = 8f
            strokeWidth = 2
            strokeColor = Color.parseColor("#E5E7EB")
            setCardBackgroundColor(Color.WHITE)
            layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                220
            ).apply {
                bottomMargin = 28
            }
        }

        val row = LinearLayout(parent.context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 32, 40, 32)
        }

        val avatarCard = MaterialCardView(parent.context).apply {
            radius = 1000f
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#E5E7EB"))
            layoutParams = LinearLayout.LayoutParams(160, 160).apply {
                marginEnd = 34
            }
        }

        val avatarImage = ImageView(parent.context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.ic_default_avatar)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        avatarCard.addView(avatarImage)

        val textBox = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val tvName = TextView(parent.context).apply {
            textSize = 28f
            setTextColor(Color.parseColor("#111827"))
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
        }

        val tvLastMessage = TextView(parent.context).apply {
            textSize = 20f
            setTextColor(Color.parseColor("#6B7280"))
            maxLines = 1
        }

        textBox.addView(tvName)
        textBox.addView(tvLastMessage)

        row.addView(avatarCard)
        row.addView(textBox)
        card.addView(row)

        return VH(card)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val user = users[position]

        holder.tvName.text = user.fullName.ifEmpty { "Аты жоқ" }

        holder.tvLastMessage.text = if (user.lastMessage.isNotEmpty()) {
            user.lastMessage
        } else {
            user.email
        }

        if (user.avatarUri.isNotEmpty()) {
            Glide.with(holder.itemView.context)
                .load(user.avatarUri)
                .placeholder(R.drawable.ic_default_avatar)
                .error(R.drawable.ic_default_avatar)
                .into(holder.avatarImage)
        } else {
            holder.avatarImage.setImageResource(R.drawable.ic_default_avatar)
        }

        holder.itemView.setOnClickListener {
            onClick(user)
        }
    }

    override fun getItemCount(): Int = users.size

    fun update(newUsers: List<ChatUser>) {
        users.clear()
        users.addAll(newUsers)
        notifyDataSetChanged()
    }
}