package com.example.goalconnect

data class Match(
    val time: String,
    val dateChip: String,
    val price: String,
    val location: String,
    val format: String,
    val currentPlayers: Int,
    val maxPlayers: Int,
    val sortTimestamp: Long = 0L,
    val teamCount: Int = 2,
    var joined: Boolean = false,
    var teamPlayers: MutableList<MutableList<String>> = mutableListOf(),
    var playerRatings: MutableMap<String, Int> = mutableMapOf(),
    val description: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = ""
)