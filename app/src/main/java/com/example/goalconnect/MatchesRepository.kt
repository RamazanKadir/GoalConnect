package com.example.goalconnect

import java.util.Calendar

object MatchesRepository {

    private val demoPlayers = listOf(
        "Cristiano Ronaldo @cristiano",
        "Lionel Messi @leomessi",
        "Kylian Mbappé @k.mbappe",
        "Erling Haaland @erling.haaland",
        "Neymar Jr @neymarjr",
        "Vinícius Jr @vinijr",
        "Kevin De Bruyne @kevindebruyne",
        "Mohamed Salah @mosalah",
        "Luka Modrić @lukamodric10",
        "Jude Bellingham @judebellingham",
        "Karim Benzema @karimbenzema",
        "Toni Kroos @toni.kr8s",
        "Sergio Ramos @sergioramos",
        "Robert Lewandowski @_rl9",
        "Harry Kane @harrykane",
        "Phil Foden @philfoden",
        "Pedri @pedri",
        "Bukayo Saka @bukayosaka87"
    )

    private val demoRatings = listOf(10, 10, 9, 9, 8, 8, 8, 8, 7, 7, 7, 7, 6, 6, 6, 5, 5, 5)

    private fun ts(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val allMatches: MutableList<Match> = mutableListOf()

    private val joinedIndexes = linkedSetOf<Int>()
    private val createdMatches = mutableListOf<Match>()

    fun ensureTeamsCreated(match: Match) {
        if (match.teamPlayers.isNotEmpty()) return

        repeat(match.teamCount) {
            match.teamPlayers.add(mutableListOf())
        }

        for (i in 0 until match.currentPlayers) {
            val teamIndex = i % match.teamCount
            match.teamPlayers[teamIndex].add(demoPlayers[i % demoPlayers.size])
        }
    }

    fun ensureRatingsCreated(match: Match) {
        val allPlayers = match.teamPlayers.flatten()

        allPlayers.forEachIndexed { index, player ->
            if (!match.playerRatings.containsKey(player)) {
                val demoIndex = demoPlayers.indexOf(player)
                match.playerRatings[player] = if (demoIndex != -1) {
                    demoRatings[demoIndex % demoRatings.size]
                } else {
                    5 + (index % 4)
                }
            }
        }
    }

    fun getPlayerRating(match: Match, player: String): Int {
        ensureRatingsCreated(match)
        return match.playerRatings[player] ?: 5
    }

    fun setPlayerRating(match: Match, player: String, rating: Int) {
        match.playerRatings[player] = rating.coerceIn(1, 10)
    }

    fun getTeamCapacity(match: Match): Int {
        return if (match.maxPlayers % match.teamCount == 0) {
            match.maxPlayers / match.teamCount
        } else {
            match.maxPlayers / match.teamCount + 1
        }
    }

    fun balanceTeamsByRating(match: Match) {
        ensureRatingsCreated(match)

        val players = match.teamPlayers.flatten().toMutableList()

        val sortedPlayers = players.sortedByDescending {
            getPlayerRating(match, it)
        }

        val newTeams = MutableList(match.teamCount) { mutableListOf<String>() }
        val teamScores = MutableList(match.teamCount) { 0 }
        val capacity = getTeamCapacity(match)

        for (player in sortedPlayers) {
            val rating = getPlayerRating(match, player)

            val targetTeamIndex = newTeams.indices
                .filter { newTeams[it].size < capacity }
                .minByOrNull { teamScores[it] }
                ?: 0

            newTeams[targetTeamIndex].add(player)
            teamScores[targetTeamIndex] += rating
        }

        match.teamPlayers = newTeams
    }

    fun addMatch(match: Match) {
        ensureTeamsCreated(match)
        ensureRatingsCreated(match)
        allMatches.add(match)
        createdMatches.add(match)
        allMatches.sortBy { it.sortTimestamp }
    }

    fun updateMatch(index: Int, updatedMatch: Match) {
        if (index !in allMatches.indices) return

        val oldMatch = allMatches[index]
        allMatches[index] = updatedMatch

        val createdIndex = createdMatches.indexOfFirst {
            it.sortTimestamp == oldMatch.sortTimestamp
        }

        if (createdIndex != -1) {
            createdMatches[createdIndex] = updatedMatch
        }
    }

    fun join(index: Int) {
        joinedIndexes.add(index)
    }

    fun leave(index: Int) {
        joinedIndexes.remove(index)
    }

    fun isJoined(index: Int): Boolean = joinedIndexes.contains(index)

    fun isCreatedByUser(match: Match): Boolean {
        val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return false
        return match.ownerUid == currentUid
    }

    fun joinedMatches(): List<Match> {
        return joinedIndexes.mapNotNull { i -> allMatches.getOrNull(i) }
    }

    fun userRelatedMatches(): List<Match> {
        val joined = joinedIndexes.mapNotNull { i -> allMatches.getOrNull(i) }

        return (createdMatches + joined)
            .distinctBy { it.sortTimestamp }
            .sortedBy { it.sortTimestamp }
    }

    fun clearJoined() {
        joinedIndexes.clear()
    }

    fun saveMatchToFirestore(
        match: Match,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()

        val teamsForFirestore = match.teamPlayers.mapIndexed { index, players ->
            hashMapOf(
                "teamNumber" to index + 1,
                "players" to players
            )
        }

        val matchMap = hashMapOf(
            "time" to match.time,
            "dateChip" to match.dateChip,
            "price" to match.price,
            "location" to match.location,
            "format" to match.format,
            "description" to match.description,
            "currentPlayers" to match.currentPlayers,
            "maxPlayers" to match.maxPlayers,
            "sortTimestamp" to match.sortTimestamp,
            "teamCount" to match.teamCount,
            "teams" to teamsForFirestore,
            "playerRatings" to match.playerRatings,
            "ownerUid" to auth.currentUser?.uid,
            "ownerEmail" to auth.currentUser?.email
        )

        db.collection("matches")
            .add(matchMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    fun loadMatchesFromFirestore(
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        db.collection("matches")
            .get()
            .addOnSuccessListener { result ->
                allMatches.clear()

                for (document in result) {
                    val teams = mutableListOf<MutableList<String>>()

                    val firestoreTeams = document.get("teams") as? List<Map<String, Any>>
                    firestoreTeams?.forEach { teamMap ->
                        val players = teamMap["players"] as? List<String> ?: emptyList()
                        teams.add(players.toMutableList())
                    }

                    val ratingsRaw = document.get("playerRatings") as? Map<String, Long>
                    val ratings = ratingsRaw
                        ?.mapValues { it.value.toInt() }
                        ?.toMutableMap()
                        ?: mutableMapOf()

                    val match = Match(
                        time = document.getString("time") ?: "",
                        dateChip = document.getString("dateChip") ?: "",
                        price = document.getString("price") ?: "",
                        location = document.getString("location") ?: "",
                        format = document.getString("format") ?: "",
                        currentPlayers = document.getLong("currentPlayers")?.toInt() ?: 0,
                        maxPlayers = document.getLong("maxPlayers")?.toInt() ?: 0,
                        sortTimestamp = document.getLong("sortTimestamp") ?: 0L,
                        teamCount = document.getLong("teamCount")?.toInt() ?: 2,
                        teamPlayers = teams,
                        playerRatings = ratings,
                        description = document.getString("description") ?: "",
                        ownerUid = document.getString("ownerUid") ?: "",
                        ownerEmail = document.getString("ownerEmail") ?: ""
                    )

                    ensureTeamsCreated(match)
                    ensureRatingsCreated(match)
                    allMatches.add(match)
                }

                allMatches.sortBy { it.sortTimestamp }
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    fun updateMatchInFirestore(
        match: Match,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        val teamsForFirestore = match.teamPlayers.mapIndexed { index, players ->
            hashMapOf(
                "teamNumber" to index + 1,
                "players" to players
            )
        }

        val updateMap = hashMapOf<String, Any>(
            "currentPlayers" to match.currentPlayers,
            "teams" to teamsForFirestore,
            "playerRatings" to match.playerRatings
        )

        db.collection("matches")
            .whereEqualTo("sortTimestamp", match.sortTimestamp)
            .get()
            .addOnSuccessListener { result ->
                val document = result.documents.firstOrNull()

                if (document == null) {
                    onFailure(Exception("Match not found in Firestore"))
                    return@addOnSuccessListener
                }

                document.reference
                    .update(updateMap)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { exception -> onFailure(exception) }
            }
            .addOnFailureListener { exception ->
                onFailure(exception)
            }
    }

    fun updateCurrentUserNameInMatches(newFullName: String) {
        val email = UserProfileRepository.email.trim()

        if (email.isEmpty()) return

        allMatches.forEach { match ->
            var changed = false

            match.teamPlayers.forEach { team ->
                for (i in team.indices) {
                    val player = team[i]

                    if (player.contains(email)) {
                        val oldRating = match.playerRatings[player] ?: 5
                        val newPlayer = "$newFullName $email"

                        team[i] = newPlayer
                        match.playerRatings.remove(player)
                        match.playerRatings[newPlayer] = oldRating

                        changed = true
                    }
                }
            }

            if (changed) {
                updateMatchInFirestore(match)
            }
        }
    }

    fun listenMatchesFromFirestore(
        onChanged: () -> Unit,
        onFailure: (Exception) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        return db.collection("matches")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onFailure(error)
                    return@addSnapshotListener
                }

                if (snapshot == null) return@addSnapshotListener

                allMatches.clear()

                for (document in snapshot.documents) {
                    val teams = mutableListOf<MutableList<String>>()

                    val firestoreTeams = document.get("teams") as? List<Map<String, Any>>
                    firestoreTeams?.forEach { teamMap ->
                        val players = teamMap["players"] as? List<String> ?: emptyList()
                        teams.add(players.toMutableList())
                    }

                    val ratingsRaw = document.get("playerRatings") as? Map<String, Long>
                    val ratings = ratingsRaw
                        ?.mapValues { it.value.toInt() }
                        ?.toMutableMap()
                        ?: mutableMapOf()

                    val match = Match(
                        time = document.getString("time") ?: "",
                        dateChip = document.getString("dateChip") ?: "",
                        price = document.getString("price") ?: "",
                        location = document.getString("location") ?: "",
                        format = document.getString("format") ?: "",
                        currentPlayers = document.getLong("currentPlayers")?.toInt() ?: 0,
                        maxPlayers = document.getLong("maxPlayers")?.toInt() ?: 0,
                        sortTimestamp = document.getLong("sortTimestamp") ?: 0L,
                        teamCount = document.getLong("teamCount")?.toInt() ?: 2,
                        teamPlayers = teams,
                        playerRatings = ratings,
                        description = document.getString("description") ?: "",
                        ownerUid = document.getString("ownerUid") ?: "",
                        ownerEmail = document.getString("ownerEmail") ?: ""
                    )

                    ensureTeamsCreated(match)
                    ensureRatingsCreated(match)
                    allMatches.add(match)
                }

                allMatches.sortBy { it.sortTimestamp }
                onChanged()
            }
    }
}