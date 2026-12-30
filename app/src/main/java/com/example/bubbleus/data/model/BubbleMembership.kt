package com.example.bubbleus.data.model

import com.google.firebase.Timestamp

data class BubbleMembership(
    val id: String = "",
    val bubbleId: String = "",
    val userId: String = "",
    val joinedAt: Timestamp? = null,
    val leftAt: Timestamp? = null
)