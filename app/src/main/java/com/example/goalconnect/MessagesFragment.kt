package com.example.goalconnect

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MessagesFragment : Fragment() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val allUsers = mutableListOf<ChatUser>()
    private val recentChats = mutableListOf<ChatUser>()

    private var isFirstLoad = true

    private lateinit var adapter: UserSearchAdapter
    private lateinit var rvUsers: RecyclerView
    private lateinit var tvHint: TextView
    private lateinit var etSearchUser: EditText

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_messages, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etSearchUser = view.findViewById(R.id.etSearchUser)
        tvHint = view.findViewById(R.id.tvHint)
        rvUsers = view.findViewById(R.id.rvUsers)

        rvUsers.layoutManager = LinearLayoutManager(requireContext())

        adapter = UserSearchAdapter(mutableListOf()) { user ->
            parentFragmentManager.beginTransaction()
                .replace(
                    R.id.fragmentContainer,
                    ChatDetailFragment.newInstance(user.uid, user.fullName, user.email)
                )
                .addToBackStack(null)
                .commit()
        }

        rvUsers.adapter = adapter

        etSearchUser.addTextChangedListener {
            val query = it.toString()

            if (query.trim().isEmpty()) {
                showRecentChats()
            } else {
                filterUsers(query)
            }
        }

        loadUsers()
        listenRecentChats()
    }

    private fun loadUsers() {
        val currentUid = auth.currentUser?.uid ?: return

        db.collection("users")
            .get()
            .addOnSuccessListener { result ->
                allUsers.clear()

                for (doc in result) {
                    if (doc.id == currentUid) continue

                    allUsers.add(
                        ChatUser(
                            uid = doc.id,
                            fullName = doc.getString("fullName") ?: "Аты жоқ",
                            email = doc.getString("email") ?: "",
                            lastMessage = "",
                            lastTimestamp = 0L,
                            avatarUri = doc.getString("avatarUri") ?: ""
                        )
                    )
                }
            }
    }

    private fun listenRecentChats() {
        val currentUid = auth.currentUser?.uid ?: return

        db.collection("chats")
            .whereArrayContains("participants", currentUid)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener

                recentChats.clear()

                for (doc in snapshot.documents) {
                    val user1Uid = doc.getString("user1Uid") ?: ""
                    val user2Uid = doc.getString("user2Uid") ?: ""
                    val lastSenderUid = doc.getString("lastSenderUid") ?: ""

                    val otherUser = if (user1Uid == currentUid) {
                        ChatUser(
                            uid = user2Uid,
                            fullName = doc.getString("user2Name") ?: "Аты жоқ",
                            email = doc.getString("user2Email") ?: "",
                            lastMessage = doc.getString("lastMessage") ?: "",
                            lastTimestamp = doc.getLong("lastTimestamp") ?: 0L
                        )
                    } else {
                        ChatUser(
                            uid = user1Uid,
                            fullName = doc.getString("user1Name") ?: "Аты жоқ",
                            email = doc.getString("user1Email") ?: "",
                            lastMessage = doc.getString("lastMessage") ?: "",
                            lastTimestamp = doc.getLong("lastTimestamp") ?: 0L
                        )
                    }

                    recentChats.add(otherUser)

                    if (!isFirstLoad && lastSenderUid.isNotEmpty() && lastSenderUid != currentUid) {
                        Toast.makeText(
                            requireContext(),
                            "Жаңа хабарлама: ${otherUser.fullName}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                recentChats.sortByDescending { it.lastTimestamp }

                if (etSearchUser.text.toString().trim().isEmpty()) {
                    showRecentChats()
                }

                if (isFirstLoad) {
                    isFirstLoad = false
                }
            }
    }

    private fun showRecentChats() {
        if (recentChats.isEmpty()) {
            adapter.update(emptyList())
            rvUsers.visibility = View.GONE
            tvHint.visibility = View.VISIBLE
            tvHint.text = "Әзірге чат жоқ. Адамның атын іздеп, чат бастаңыз"
        } else {
            adapter.update(recentChats)
            tvHint.visibility = View.GONE
            rvUsers.visibility = View.VISIBLE
        }
    }

    private fun filterUsers(query: String) {
        val q = query.trim().lowercase()

        if (q.isEmpty()) {
            showRecentChats()
            return
        }

        val filtered = allUsers.filter {
            it.fullName.lowercase().contains(q) ||
                    it.email.lowercase().contains(q)
        }

        adapter.update(filtered)

        if (filtered.isEmpty()) {
            rvUsers.visibility = View.GONE
            tvHint.visibility = View.VISIBLE
            tvHint.text = "Қолданушы табылмады"
        } else {
            tvHint.visibility = View.GONE
            rvUsers.visibility = View.VISIBLE
        }
    }
}