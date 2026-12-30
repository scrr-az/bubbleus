package com.example.bubbleus.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.bubbleus.ui.component.InterestOption
import com.example.bubbleus.ui.viewmodel.BubbleViewModel

@Composable
fun BubbleScreen(
    bubbleId: String,
    navController: NavController,
    bubbleViewModel: BubbleViewModel
) {
    bubbleViewModel.observeMembers(bubbleId)
    val state by bubbleViewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(onClick = { navController.navigate("home") }) {
                Text("Go Back")
            }
        }

        item {
            Text(
                text = "Bubble $bubbleId",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(
            items = state.membersofBubble,
            key = { it.id }
        ) { member ->
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                ) {

                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = "${member.occupation} at ${member.company}"
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    member.interests.forEach { interest ->

                        InterestOption(
                            interest = interest,
                            selected = false,
                            onClick = {}
                        )
                    }

                }
            }
        }
    }
}