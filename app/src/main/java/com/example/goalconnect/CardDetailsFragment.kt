package com.example.goalconnect

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.FirebaseFirestore
import com.bumptech.glide.Glide
import com.google.firebase.firestore.ListenerRegistration

class CardDetailsFragment : Fragment() {

    companion object {
        fun newInstance(match: Match): CardDetailsFragment {
            val fragment = CardDetailsFragment()
            val args = Bundle().apply {
                putString("time", match.time)
                putString("dateChip", match.dateChip)
                putString("price", match.price)
                putString("location", match.location)
                putString("format", match.format)
                putString("description", match.description)
                putInt("currentPlayers", match.currentPlayers)
                putInt("maxPlayers", match.maxPlayers)
                putLong("sortTimestamp", match.sortTimestamp)
                putInt("teamCount", match.teamCount)
            }
            fragment.arguments = args
            return fragment
        }
    }

    private var matchIndex: Int = -1
    private var currentMatch: Match? = null
    private var isAdmin: Boolean = false
    private var matchListener: ListenerRegistration? = null

    private var isJoinOperationRunning = false

    private lateinit var tvDetailsDate: TextView
    private lateinit var tvDetailsTime: TextView
    private lateinit var tvDetailsPrice: TextView
    private lateinit var tvDetailsFormatLocation: TextView
    private lateinit var tvParticipants: TextView
    private lateinit var tvFreeSeats: TextView
    private lateinit var playerContainer: LinearLayout
    private lateinit var btnJoinDirect: MaterialButton
    private lateinit var btnAiBalance: MaterialButton



    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_card_details, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<ImageView>(R.id.btnBackCard).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        tvDetailsDate = view.findViewById(R.id.tvDetailsDate)
        tvDetailsTime = view.findViewById(R.id.tvDetailsTime)
        tvDetailsPrice = view.findViewById(R.id.tvDetailsPrice)
        tvDetailsFormatLocation = view.findViewById(R.id.tvDetailsFormatLocation)
        tvParticipants = view.findViewById(R.id.tvParticipants)
        tvFreeSeats = view.findViewById(R.id.tvFreeSeats)
        playerContainer = view.findViewById(R.id.playerContainer)
        btnJoinDirect = view.findViewById(R.id.btnRequestJoin)
        btnAiBalance = view.findViewById(R.id.btnAiBalance)

        findCurrentMatch()
        refreshUi()
        startMatchLiveListener()

        btnJoinDirect.setOnClickListener {
            handleJoinButton()
        }

        btnAiBalance.setOnClickListener {
            balanceTeamsWithAi()
        }
    }

    private fun findCurrentMatch() {
        val dateChip = arguments?.getString("dateChip").orEmpty()
        val time = arguments?.getString("time").orEmpty()
        val location = arguments?.getString("location").orEmpty()
        val format = arguments?.getString("format").orEmpty()
        val sortTimestamp = arguments?.getLong("sortTimestamp") ?: 0L

        matchIndex = MatchesRepository.allMatches.indexOfFirst {
            it.sortTimestamp == sortTimestamp &&
                    it.time == time &&
                    it.dateChip == dateChip &&
                    it.location == location &&
                    it.format == format
        }

        if (matchIndex != -1) {
            currentMatch = MatchesRepository.allMatches[matchIndex]
            MatchesRepository.ensureTeamsCreated(currentMatch!!)
            MatchesRepository.ensureRatingsCreated(currentMatch!!)
            isAdmin = MatchesRepository.isCreatedByUser(currentMatch!!)
        }
    }
    private fun refreshUi() {
        val match = currentMatch ?: return

        tvDetailsDate.text = match.dateChip
        tvDetailsTime.text = match.time
        tvDetailsPrice.text = match.price

        tvDetailsFormatLocation.text = if (match.description.isNotEmpty()) {
            "${match.format} • ${match.location}\n${match.description}"
        } else {
            "${match.format} • ${match.location}"
        }

        tvParticipants.text = "Ойыншылар: ${match.currentPlayers} / ${match.maxPlayers}"
        tvFreeSeats.text = "Бос орын: ${match.maxPlayers - match.currentPlayers}"

        btnAiBalance.visibility = View.VISIBLE

        buildTeams(match)

        val alreadyJoined = isCurrentUserInMatch(match)
        val hasSeat = match.currentPlayers < match.maxPlayers

        when {
            alreadyJoined -> {
                btnJoinDirect.text = "Ойыннан шығу"
                btnJoinDirect.isEnabled = true
                btnJoinDirect.setBackgroundColor(Color.parseColor("#E53935"))
            }

            hasSeat -> {
                btnJoinDirect.text = "Қосылу"
                btnJoinDirect.isEnabled = true
                btnJoinDirect.setBackgroundColor(Color.parseColor("#0B8F64"))
            }

            else -> {
                btnJoinDirect.text = "Орын жоқ"
                btnJoinDirect.isEnabled = false
                btnJoinDirect.setBackgroundColor(Color.parseColor("#9CA3AF"))
            }
        }
    }

    private fun handleJoinButton() {
        if (isJoinOperationRunning) return

        if (!UserProfileRepository.isAccountCreated) {
            Toast.makeText(requireContext(), "Алдымен аккаунт ашыңыз", Toast.LENGTH_SHORT).show()

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ProfileFragment())
                .addToBackStack(null)
                .commit()
            return
        }

        if (matchIndex == -1) {
            Toast.makeText(requireContext(), "Ойын табылмады", Toast.LENGTH_SHORT).show()
            return
        }

        isJoinOperationRunning = true
        btnJoinDirect.isEnabled = false

        val match = MatchesRepository.allMatches[matchIndex]
        val alreadyJoined = isCurrentUserInMatch(match)

        if (alreadyJoined) {
            val removed = removeCurrentUserFromTeams(match)

            if (!removed) {
                Toast.makeText(requireContext(), "Сіз команда тізімінен табылмадыңыз", Toast.LENGTH_SHORT).show()
                isJoinOperationRunning = false
                refreshUi()
                return
            }

            MatchesRepository.leave(matchIndex)

            val updated = match.copy(
                currentPlayers = match.teamPlayers.flatten().size,
                teamPlayers = match.teamPlayers,
                playerRatings = match.playerRatings
            )

            MatchesRepository.updateMatch(matchIndex, updated)
            MatchesRepository.updateMatchInFirestore(
                match = updated,
                onSuccess = {
                    currentMatch = updated
                    UserProfileRepository.decreasePlayedMatchesCount()

                    Toast.makeText(requireContext(), "Сіз ойыннан шықтыңыз", Toast.LENGTH_SHORT).show()

                    isJoinOperationRunning = false
                    refreshUi()
                },
                onFailure = { exception ->
                    Toast.makeText(
                        requireContext(),
                        "Қате: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    isJoinOperationRunning = false
                    refreshUi()
                }
            )
            return
        }

        if (match.currentPlayers >= match.maxPlayers) {
            Toast.makeText(requireContext(), "Бұл ойында бос орын жоқ", Toast.LENGTH_SHORT).show()
            isJoinOperationRunning = false
            refreshUi()
            return
        }

        isJoinOperationRunning = false
        showTeamChooseDialog(match)
    }

    private fun showTeamChooseDialog(match: Match) {
        val capacity = MatchesRepository.getTeamCapacity(match)

        val teamTitles = Array(match.teamCount) { index ->
            val count = match.teamPlayers.getOrNull(index)?.size ?: 0
            if (count >= capacity) {
                "Команда ${index + 1} — $count/$capacity (толы)"
            } else {
                "Команда ${index + 1} — $count/$capacity"
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Қай командаға қосыласыз?")
            .setItems(teamTitles) { _, which ->
                val team = match.teamPlayers[which]

                if (team.size >= capacity) {
                    Toast.makeText(requireContext(), "Бұл команда толы", Toast.LENGTH_SHORT).show()
                    return@setItems
                }

                val userName = if (UserProfileRepository.fullName.isNotEmpty()) {
                    UserProfileRepository.fullName
                } else {
                    "Қолданушы"
                }

                val userAccount = if (UserProfileRepository.email.isNotEmpty()) {
                    UserProfileRepository.email
                } else {
                    "@user"
                }

                val player = "$userName $userAccount"

                team.add(player)
                match.playerRatings[player] = 5
                MatchesRepository.join(matchIndex)

                val updated = match.copy(
                    currentPlayers = match.currentPlayers + 1,
                    teamPlayers = match.teamPlayers,
                    playerRatings = match.playerRatings
                )

                MatchesRepository.updateMatch(matchIndex, updated)
                MatchesRepository.updateMatchInFirestore(updated)
                currentMatch = updated

                UserProfileRepository.saveLastPlayedTime(System.currentTimeMillis())
                UserProfileRepository.increasePlayedMatchesCount()

                Toast.makeText(requireContext(), "Сіз ойынға қосылдыңыз", Toast.LENGTH_SHORT).show()
                refreshUi()
            }
            .setNegativeButton("Болдырмау", null)
            .show()
    }
    private fun removeCurrentUserFromTeams(match: Match): Boolean {
        val email = UserProfileRepository.email.trim().lowercase()
        val fullName = UserProfileRepository.fullName.trim().lowercase()

        for (team in match.teamPlayers) {
            val index = team.indexOfFirst { player ->
                val p = player.trim().lowercase()

                val foundByEmail = email.isNotEmpty() && p.contains(email)
                val foundByName = fullName.isNotEmpty() && p.contains(fullName)

                foundByEmail || foundByName
            }

            if (index != -1) {
                val player = team[index]
                team.removeAt(index)
                match.playerRatings.remove(player)
                return true
            }
        }

        return false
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

    private fun balanceTeamsWithAi() {
        val match = currentMatch ?: return

        if (match.currentPlayers < 2) {
            Toast.makeText(requireContext(), "Команданы бөлу үшін кемінде 2 ойыншы керек", Toast.LENGTH_SHORT).show()
            return
        }

        MatchesRepository.balanceTeamsByRating(match)
        MatchesRepository.updateMatch(matchIndex, match)
        MatchesRepository.updateMatchInFirestore(match)
        currentMatch = match

        Toast.makeText(requireContext(), "Командалар балл бойынша тең бөлінді", Toast.LENGTH_SHORT).show()
        refreshUi()
    }

    private fun removeSpecificPlayer(targetPlayer: String) {
        val match = currentMatch ?: return

        for (team in match.teamPlayers) {
            val index = team.indexOf(targetPlayer)

            if (index != -1) {
                team.removeAt(index)
                match.playerRatings.remove(targetPlayer)

                val updated = match.copy(
                    currentPlayers = if (match.currentPlayers > 0) match.currentPlayers - 1 else 0,
                    teamPlayers = match.teamPlayers,
                    playerRatings = match.playerRatings
                )

                MatchesRepository.updateMatch(matchIndex, updated)
                MatchesRepository.updateMatchInFirestore(updated)
                currentMatch = updated

                Toast.makeText(requireContext(), "Ойыншы өшірілді", Toast.LENGTH_SHORT).show()
                refreshUi()
                return
            }
        }
    }

    private fun showRatingDialog(player: String) {
        val match = currentMatch ?: return
        val currentRating = MatchesRepository.getPlayerRating(match, player)

        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(currentRating.toString())
            hint = "1-10"
            setPadding(32, 24, 32, 24)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Ойыншыға балл берегу")
            .setMessage(player)
            .setView(input)
            .setNegativeButton("Болдырмау", null)
            .setPositiveButton("Сақтау") { _, _ ->
                val rating = input.text.toString().toIntOrNull()

                if (rating == null || rating !in 1..10) {
                    Toast.makeText(requireContext(), "Балл 1 мен 10 арасында болуы керек", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                MatchesRepository.setPlayerRating(match, player, rating)
                MatchesRepository.updateMatch(matchIndex, match)
                MatchesRepository.updateMatchInFirestore(match)

                Toast.makeText(requireContext(), "Балл сақталды", Toast.LENGTH_SHORT).show()
                refreshUi()
            }
            .show()
    }

    private fun buildTeams(match: Match) {
        playerContainer.removeAllViews()

        val capacity = MatchesRepository.getTeamCapacity(match)

        val horizontalScroll = HorizontalScrollView(requireContext()).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        val teamsRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(0, 4, 0, 4)
        }

        for (teamIndex in 0 until match.teamCount) {
            val players = match.teamPlayers.getOrNull(teamIndex) ?: mutableListOf()
            val teamScore = players.sumOf { MatchesRepository.getPlayerRating(match, it) }

            val teamCard = MaterialCardView(requireContext()).apply {
                radius = 34f
                cardElevation = 2f
                strokeWidth = 1
                strokeColor = Color.parseColor("#E5E7EB")
                setCardBackgroundColor(Color.parseColor("#FFFFFF"))
                layoutParams = LinearLayout.LayoutParams(
                    900,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = 26
                }
            }

            val teamLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(28, 26, 28, 26)
            }

            val teamTitle = TextView(requireContext()).apply {
                text = "Команда ${teamIndex + 1}"
                textSize = 22f
                setTextColor(Color.parseColor("#111827"))
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 0, 0, 4)
            }

            val teamSubtitle = TextView(requireContext()).apply {
                text = "$teamScore балл • ${players.size}/$capacity ойыншы"
                textSize = 15f
                setTextColor(Color.parseColor("#6B7280"))
                setPadding(0, 0, 0, 20)
            }

            teamLayout.addView(teamTitle)
            teamLayout.addView(teamSubtitle)

            for (slotIndex in 0 until capacity) {
                val player = players.getOrNull(slotIndex)
                teamLayout.addView(createPlayerCard(player, match))
            }

            teamCard.addView(teamLayout)
            teamsRow.addView(teamCard)
        }

        horizontalScroll.addView(teamsRow)
        playerContainer.addView(horizontalScroll)
    }

    private fun createPlayerCard(player: String?, match: Match): MaterialCardView {
        val playerCard = MaterialCardView(requireContext()).apply {
            radius = 24f
            cardElevation = 3f
            strokeWidth = 1
            strokeColor = Color.parseColor("#E5E7EB")
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                220
            ).apply {
                bottomMargin = 18
            }
        }

        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(26, 20, 26, 20)
        }

        val avatarCard = MaterialCardView(requireContext()).apply {
            radius = 100f
            cardElevation = 0f
            strokeWidth = 1
            strokeColor = Color.parseColor("#E5E7EB")
            setCardBackgroundColor(
                if (player == null) Color.parseColor("#F3F4F6")
                else Color.parseColor("#E5E7EB")
            )
            layoutParams = LinearLayout.LayoutParams(130, 130).apply {
                marginEnd = 24
            }
        }

        if (player != null) {
            val avatar = ImageView(requireContext()).apply {
                setImageResource(R.drawable.ic_default_avatar)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
            }
            loadPlayerAvatar(player, avatar)
            avatarCard.addView(avatar)
        }

        val textBox = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        if (player == null) {
            textBox.addView(TextView(requireContext()).apply {
                text = "Бос орын"
                textSize = 20f
                setTextColor(Color.parseColor("#9CA3AF"))
                setTypeface(typeface, Typeface.BOLD)
            })

            textBox.addView(TextView(requireContext()).apply {
                text = "ойыншы күтілуде"
                textSize = 15f
                setTextColor(Color.parseColor("#D1D5DB"))
            })
        } else {
            val parts = player.split(" ")
            val account = parts.lastOrNull().orEmpty()
            val name = player.removeSuffix(account).trim()
            val rating = MatchesRepository.getPlayerRating(match, player)

            textBox.addView(TextView(requireContext()).apply {
                text = name
                textSize = 20f
                setTextColor(Color.parseColor("#111827"))
                setTypeface(typeface, Typeface.BOLD)
                maxLines = 1
            })

            textBox.addView(TextView(requireContext()).apply {
                text = "$rating/10 рейтинг"
                textSize = 15f
                setTextColor(Color.parseColor("#6B7280"))
                maxLines = 1
            })

            playerCard.setOnClickListener {
                showRatingDialog(player)
            }
        }

        row.addView(avatarCard)
        row.addView(textBox)

        if (player != null) {
            val myEmail = UserProfileRepository.email.trim().lowercase()
            val isMyCard = myEmail.isNotEmpty() && player.lowercase().contains(myEmail)

            if (isAdmin && !isMyCard) {

                row.addView(TextView(requireContext()).apply {
                    text = "✉️"
                    textSize = 22f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    setBackgroundColor(Color.parseColor("#229ED9"))
                    setPadding(14, 8, 14, 8)

                    setOnClickListener {
                        openChatWithPlayer(player)
                    }
                })

                row.addView(TextView(requireContext()).apply {
                    text = "✕"
                    textSize = 28f
                    setTextColor(Color.parseColor("#DC2626"))
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(18, 0, 0, 0)

                    setOnClickListener {
                        removeSpecificPlayer(player)
                    }
                })
            }
        }


        playerCard.addView(row)
        return playerCard
    }


    private fun openChatWithPlayer(player: String) {
        val playerEmail = player.split(" ").lastOrNull().orEmpty()

        if (playerEmail.isEmpty() || !playerEmail.contains("@")) {
            Toast.makeText(
                requireContext(),
                "Ойыншының email табылмады",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .whereEqualTo("email", playerEmail)
            .get()
            .addOnSuccessListener { result ->
                val doc = result.documents.firstOrNull()

                if (doc == null) {
                    Toast.makeText(
                        requireContext(),
                        "Қолданушы табылмады",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnSuccessListener
                }

                parentFragmentManager.beginTransaction()
                    .replace(
                        R.id.fragmentContainer,
                        ChatDetailFragment.newInstance(
                            doc.id,
                            doc.getString("fullName") ?: "Аты жоқ",
                            doc.getString("email") ?: ""
                        )
                    )
                    .addToBackStack(null)
                    .commit()
            }
            .addOnFailureListener {
                Toast.makeText(
                    requireContext(),
                    "Чатты ашу қатесі",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun loadPlayerAvatar(player: String, imageView: ImageView) {
        val email = player.split(" ").lastOrNull().orEmpty()

        if (!email.contains("@")) {
            imageView.setImageResource(R.drawable.ic_default_avatar)
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { result ->
                val doc = result.documents.firstOrNull()
                val avatarUri = doc?.getString("avatarUri").orEmpty()

                if (avatarUri.isNotEmpty()) {
                    if (!isAdded || view == null) return@addOnSuccessListener

                    Glide.with(imageView.context)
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

    private fun startMatchLiveListener() {
        val match = currentMatch ?: return

        matchListener?.remove()

        matchListener = FirebaseFirestore.getInstance()
            .collection("matches")
            .whereEqualTo("sortTimestamp", match.sortTimestamp)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(
                        requireContext(),
                        "Матч жаңарту қатесі: ${error.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addSnapshotListener
                }

                val doc = snapshot?.documents?.firstOrNull() ?: return@addSnapshotListener

                val teams = mutableListOf<MutableList<String>>()

                val firestoreTeams = doc.get("teams") as? List<Map<String, Any>>
                firestoreTeams?.forEach { teamMap ->
                    val players = teamMap["players"] as? List<String> ?: emptyList()
                    teams.add(players.toMutableList())
                }

                val ratingsRaw = doc.get("playerRatings") as? Map<String, Long>
                val ratings = ratingsRaw
                    ?.mapValues { it.value.toInt() }
                    ?.toMutableMap()
                    ?: mutableMapOf()

                val updatedMatch = Match(
                    time = doc.getString("time") ?: "",
                    dateChip = doc.getString("dateChip") ?: "",
                    price = doc.getString("price") ?: "",
                    location = doc.getString("location") ?: "",
                    format = doc.getString("format") ?: "",
                    currentPlayers = doc.getLong("currentPlayers")?.toInt() ?: 0,
                    maxPlayers = doc.getLong("maxPlayers")?.toInt() ?: 0,
                    sortTimestamp = doc.getLong("sortTimestamp") ?: 0L,
                    teamCount = doc.getLong("teamCount")?.toInt() ?: 2,
                    teamPlayers = teams,
                    playerRatings = ratings,
                    description = doc.getString("description") ?: "",
                    ownerUid = doc.getString("ownerUid") ?: "",
                    ownerEmail = doc.getString("ownerEmail") ?: ""
                )

                MatchesRepository.ensureTeamsCreated(updatedMatch)
                MatchesRepository.ensureRatingsCreated(updatedMatch)

                currentMatch = updatedMatch
                isAdmin = MatchesRepository.isCreatedByUser(updatedMatch)

                val index = MatchesRepository.allMatches.indexOfFirst {
                    it.sortTimestamp == updatedMatch.sortTimestamp
                }

                if (index != -1) {
                    MatchesRepository.updateMatch(index, updatedMatch)
                    matchIndex = index
                }

                refreshUi()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        matchListener?.remove()
        matchListener = null
    }
}