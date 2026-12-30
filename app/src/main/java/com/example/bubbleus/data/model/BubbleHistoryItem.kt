package com.example.bubbleus.data.model

import com.google.firebase.Timestamp

data class BubbleHistoryItem(
    val bubbleId: String = "",
    val joinedAt: Timestamp? = null,
    val leftAt: Timestamp? = null,
    val members: List<User> = emptyList()
)