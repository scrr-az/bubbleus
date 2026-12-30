package com.example.bubbleus.data.model

data class UserProfile(
    val name: String = "",
    val occupation: String = "",
    val company: String = "",
    val linkedinUrl: String = "",
    val interestIds: List<String> = emptyList()
)