package com.example.bubbleus.data.model

import com.google.firebase.Timestamp

data class Bubble(
    val id: String = "",
    val name: String = "New Bubble",
    val activeAt: Timestamp? = null,
    val members: List<String> = emptyList()
)