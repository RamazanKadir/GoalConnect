package com.example.goalconnect

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ChatDetailFragment : Fragment() {

    companion object {
        fun newInstance(uid: String, name: String, email: String): ChatDetailFragment {
            return ChatDetailFragment().apply {
                arguments = Bundle().apply {
                    putString("uid", uid)
                    putString("name", name)
                    putString("email", email)
                }
            }
        }
    }

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var adapter: ChatMessagesAdapter
    private lateinit var rv: RecyclerView
    private lateinit var etMessage: EditText

    private var otherUid = ""
    private var otherName = ""
    private var otherEmail = ""
    private var otherPhone = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_chat_detail, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        otherUid = arguments?.getString("uid").orEmpty()
        otherName = arguments?.getString("name").orEmpty()
        otherEmail = arguments?.getString("email").orEmpty()

        val btnBack = view.findViewById<ImageView>(R.id.btnBackChat)
        val tvChatName = view.findViewById<TextView>(R.id.tvChatName)
        val tvChatEmail = view.findViewById<TextView>(R.id.tvChatEmail)
        val ivChatAvatar = view.findViewById<ImageView>(R.id.ivChatAvatar)
        val btnSend = view.findViewById<MaterialButton>(R.id.btnSendMessage)

        rv = view.findViewById(R.id.rvChatMessages)
        etMessage = view.findViewById(R.id.etMessage)

        tvChatName.text = otherName.ifEmpty { "Аты жоқ" }
        tvChatEmail.text = otherEmail

        loadOtherUserInfo(ivChatAvatar)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        tvChatName.setOnClickListener {
            showUserPhoneDialog()
        }

        tvChatEmail.setOnClickListener {
            showUserPhoneDialog()
        }

        ivChatAvatar.setOnClickListener {
            showUserPhoneDialog()
        }

        val currentUid = auth.currentUser?.uid ?: ""

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = ChatMessagesAdapter(mutableListOf(), currentUid)
        rv.adapter = adapter

        listenMessages()

        btnSend.setOnClickListener {
            sendMessage()
        }
    }

    private fun getChatId(): String {
        val currentUid = auth.currentUser?.uid.orEmpty()
        return listOf(currentUid, otherUid).sorted().joinToString("_")
    }

    private fun listenMessages() {
        val chatId = getChatId()

        db.collection("chats")
            .document(chatId)
            .collection("messages")
            .orderBy("createdAt")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener

                val messages = snapshot.documents.map {
                    ChatMessage(
                        text = it.getString("text") ?: "",
                        senderUid = it.getString("senderUid") ?: "",
                        createdAt = it.getLong("createdAt") ?: 0L
                    )
                }

                adapter.update(messages)

                if (messages.isNotEmpty()) {
                    rv.scrollToPosition(messages.size - 1)
                }
            }
    }

    private fun sendMessage() {
        val text = etMessage.text.toString().trim()
        val currentUser = auth.currentUser ?: return
        val currentUid = currentUser.uid

        if (text.isEmpty()) return

        val chatId = getChatId()
        val now = System.currentTimeMillis()

        val currentName = UserProfileRepository.fullName.ifEmpty {
            currentUser.email ?: "User"
        }

        val currentEmail = currentUser.email ?: UserProfileRepository.email

        val messageMap = hashMapOf(
            "text" to text,
            "senderUid" to currentUid,
            "receiverUid" to otherUid,
            "createdAt" to now
        )

        val chatMap = hashMapOf(
            "participants" to listOf(currentUid, otherUid),
            "lastMessage" to text,
            "lastTimestamp" to now,
            "lastSenderUid" to currentUid,
            "user1Uid" to currentUid,
            "user1Name" to currentName,
            "user1Email" to currentEmail,
            "user2Uid" to otherUid,
            "user2Name" to otherName,
            "user2Email" to otherEmail
        )

        db.collection("chats")
            .document(chatId)
            .set(chatMap)
            .addOnSuccessListener {
                db.collection("chats")
                    .document(chatId)
                    .collection("messages")
                    .add(messageMap)

                etMessage.setText("")
            }
    }

    private fun loadOtherUserInfo(imageView: ImageView) {
        db.collection("users")
            .document(otherUid)
            .get()
            .addOnSuccessListener { doc ->
                val avatarUri = doc.getString("avatarUri").orEmpty()
                otherPhone = doc.getString("phone").orEmpty()

                if (avatarUri.isNotEmpty()) {
                    Glide.with(this)
                        .load(avatarUri)
                        .placeholder(R.drawable.ic_default_avatar)
                        .error(R.drawable.ic_default_avatar)
                        .into(imageView)
                } else {
                    imageView.setImageResource(R.drawable.ic_default_avatar)
                }
            }
            .addOnFailureListener {
                imageView.setImageResource(R.drawable.ic_default_avatar)
            }
    }

    private fun showUserPhoneDialog() {
        val phoneText = if (otherPhone.isNotEmpty()) {
            otherPhone
        } else {
            "Телефон көрсетілмеген"
        }

        AlertDialog.Builder(requireContext())
            .setTitle(otherName)
            .setMessage("Телефон: $phoneText")
            .setPositiveButton("Жабу", null)
            .show()
    }
}