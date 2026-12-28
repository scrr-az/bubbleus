package com.example.bubbleus.data.model

data class User(
    val id: String = "",
    val name: String = "",
    val interestIds: List<String> = emptyList(),
    val currentBubbleId: String? = null
)