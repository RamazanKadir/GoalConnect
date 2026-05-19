package com.example.goalconnect

data class ChatUser(
    val uid: String,
    val fullName: String,
    val email: String,
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L,
    val avatarUri: String = ""
)