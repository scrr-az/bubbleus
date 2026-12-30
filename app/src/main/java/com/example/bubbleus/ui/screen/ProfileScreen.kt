package com.example.bubbleus.ui.screen

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import com.example.bubbleus.ui.component.Header

@Composable
fun ProfileScreen(
    onBackClick : () -> Unit
){

    LazyColumn() {
        item {
            Header(
                hasBackButton = true,
                onBackClick,
                hasProfileButton = false, onProfileClick = {}
            )
        }
    }
}