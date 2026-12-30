package com.example.bubbleus.ui.screen

import android.os.Build
import androidx.annotation.RequiresApi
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.bubbleus.data.model.Bubble
import com.example.bubbleus.ui.component.Header
import com.example.bubbleus.ui.component.InterestOption
import com.example.bubbleus.ui.viewmodel.BubbleViewModel
import java.time.Duration
import java.time.Instant
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BubbleScreen(
    bubbleId: String,
    navController: NavController,
    bubbleViewModel: BubbleViewModel
) {
    val state by bubbleViewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(bubbleId) {
        bubbleViewModel.observeMembers(bubbleId)

        onDispose {
            bubbleViewModel.stopObservingMembers()
        }
    }

    // Update current time every second.
    var currentTime by remember {
        mutableStateOf(Instant.now())
    }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Instant.now()
            delay(1000L.milliseconds)
        }
    }

    // Get the current bubble from the latest state.
    val pageBubble = state.bubbles.firstOrNull {
        it.id == bubbleId
    }

    val activeAt = pageBubble?.activeAt?.toInstant()

    val duration = activeAt?.let {
        Duration.between(it, currentTime)
    }

    val hours = duration?.toHours() ?: 0
    val minutes = duration?.toMinutes()?.rem(60) ?: 0
    val seconds = duration?.seconds?.rem(60) ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Header(
                hasBackButton = true,
                onBackClick = {bubbleViewModel.stopObservingMembers(); navController.navigate("home")},
                hasProfileButton = true,
                onProfileClick = {bubbleViewModel.stopObservingMembers(); navController.navigate("profile")}
            )
        }

        item {
            Text(
                text = "Bubble $bubbleId",
                style = MaterialTheme.typography.titleLarge
            )
        }

        item {
            Text(
                text = if (hours >=1)
                "active for ${hours}:${minutes} hours"
                else if (minutes > 0 || seconds > 0)
                "active for ${minutes}:${seconds} min"
                else
                "not active"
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