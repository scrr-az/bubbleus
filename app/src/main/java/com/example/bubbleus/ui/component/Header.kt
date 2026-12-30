package com.example.bubbleus.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun Header(
    hasBackButton: Boolean,
    onBackClick: () -> Unit,
    hasProfileButton: Boolean,
    onProfileClick: () -> Unit
){
    Row(){
        if (hasBackButton)
            Button(onClick = onBackClick) {
                Text("Back")
            }

        Text(
            text = "BubbleUs",
            style = MaterialTheme.typography.titleLarge
        )

        if (hasProfileButton)
            Button(onClick = onProfileClick) {
                Text("Profile")
            }
    }
}