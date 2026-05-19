package com.example.goalconnect

data class ChatMessage(
    val text: String,
    val senderUid: String,
    val createdAt: Long
)