package com.example.bubbleus.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.example.bubbleus.ui.component.Header
import com.example.bubbleus.ui.viewmodel.BubbleViewModel

@Composable
fun HomeScreen(
    viewModel: BubbleViewModel,
    onLogout: () -> Unit,
    navController: NavController
) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item{
            Header(
                hasBackButton = false, onBackClick = {},
                hasProfileButton = true,
                onProfileClick = {navController.navigate("profile")}
            )
        }

        item {
            Text(
                text = "Explore Bubbles",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        items(
            items = state.bubbles,
            key = { it.id }
        ) { bubble ->

            val isCurrentBubble =
                state.currentBubbleId == bubble.id

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .clickable{
                            navController.navigate("bubble/${bubble.id}")
                        }
                ) {
                    Text(
                        text = "Bubble " + bubble.id
                    )

                    Text(
                        text = bubble.name,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = "${bubble.members.size} participants"
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    when {

                        isCurrentBubble -> {

                            Button(
                                onClick = {
                                    viewModel.leaveBubble()
                                },
                                enabled = !state.isActionInProgress,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Leave Bubble")
                            }
                        }

                        state.currentBubbleId != null -> {

                            Text(
                                text = "You already belong to another bubble",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        else -> {

                            Button(
                                onClick = {
                                    viewModel.joinBubble(bubble.id)
                                },
                                enabled = !state.isActionInProgress,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Join Bubble")
                            }
                        }
                    }
                }
            }
        }

        if (state.error != null) {

            item {
                Text(
                    text = state.error ?: "",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        item{ Button(
            onClick = onLogout
        ) {
            Text("Logout")
        }}

    }
}