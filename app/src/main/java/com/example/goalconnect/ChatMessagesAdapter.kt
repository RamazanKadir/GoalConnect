package com.example.goalconnect

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class ChatMessagesAdapter(
    private val messages: MutableList<ChatMessage>,
    private val currentUid: String
) : RecyclerView.Adapter<ChatMessagesAdapter.VH>() {

    class VH(val root: LinearLayout) : RecyclerView.ViewHolder(root) {
        val bubble: MaterialCardView = root.getChildAt(0) as MaterialCardView
        val tvMessage: TextView = bubble.getChildAt(0) as TextView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val root = LinearLayout(parent.context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
            setPadding(8, 4, 8, 4)
        }

        val bubble = MaterialCardView(parent.context).apply {
            radius = 22f
            cardElevation = 1f
            strokeWidth = 0
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val tvMessage = TextView(parent.context).apply {
            textSize = 16f
            setPadding(18, 12, 18, 12)
            maxWidth = 720
        }

        bubble.addView(tvMessage)
        root.addView(bubble)

        return VH(root)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val msg = messages[position]
        val isMine = msg.senderUid == currentUid

        holder.tvMessage.text = msg.text

        if (isMine) {
            holder.root.gravity = Gravity.END

            holder.bubble.setCardBackgroundColor(Color.parseColor("#0B8F64"))
            holder.tvMessage.setTextColor(Color.WHITE)
            holder.tvMessage.setTypeface(null, Typeface.NORMAL)

            holder.bubble.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = 80
                marginEnd = 0
            }
        } else {
            holder.root.gravity = Gravity.START

            holder.bubble.setCardBackgroundColor(Color.WHITE)
            holder.tvMessage.setTextColor(Color.parseColor("#111827"))
            holder.tvMessage.setTypeface(null, Typeface.NORMAL)

            holder.bubble.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = 0
                marginEnd = 80
            }
        }
    }

    override fun getItemCount(): Int = messages.size

    fun update(newMessages: List<ChatMessage>) {
        messages.clear()
        messages.addAll(newMessages)
        notifyDataSetChanged()
    }
}