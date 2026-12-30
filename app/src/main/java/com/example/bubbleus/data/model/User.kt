package com.example.bubbleus.data.model

data class User(
    val id: String = "",
    val name: String = "",
    val interests: List<Interest> = emptyList(),
    val currentBubbleId: String? = null,
    val occupation: String = "",
    val company: String = "",
    val linkedinLink: String? = null
)