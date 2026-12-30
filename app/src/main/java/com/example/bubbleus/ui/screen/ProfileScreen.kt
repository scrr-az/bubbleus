package com.example.bubbleus.ui.screen

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bubbleus.auth.AuthController
import com.example.bubbleus.data.model.BubbleHistoryItem
import com.example.bubbleus.data.repository.ProfileRepository
import com.example.bubbleus.ui.component.Header
import com.example.bubbleus.ui.component.InterestOption
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    profileRepository: ProfileRepository,
    authController: AuthController,
    onBackClick: () -> Unit
) {

    var name by rememberSaveable { mutableStateOf("") }
    var occupation by rememberSaveable { mutableStateOf("") }
    var company by rememberSaveable { mutableStateOf("") }
    var linkedinUrl by rememberSaveable { mutableStateOf("") }

    var selectedInterests by remember {
        mutableStateOf(setOf<String>())
    }

    var profileLoaded by remember {
        mutableStateOf(false)
    }

    // Load profile when screen opens.

    LaunchedEffect(Unit) {
        profileRepository.loadProfile()
    }

    // Populate fields when profile is retrieved.

    LaunchedEffect(profileRepository.userProfile) {

        profileRepository.userProfile?.let { profile ->

            name = profile.name
            occupation = profile.occupation
            company = profile.company
            linkedinUrl = profile.linkedinUrl

            selectedInterests =
                profile.interestIds.toSet()

            profileLoaded = true
        }
    }


    var bubbleHistory by remember {
        mutableStateOf<List<BubbleHistoryItem>>(emptyList())
    }

    var isLoadingHistory by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {

        isLoadingHistory = true

        try {
            bubbleHistory = profileRepository.loadBubbleHistory()
        } catch (e: Exception) {
            // Handle error.
        } finally {
            isLoadingHistory = false
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Header(
            hasBackButton = true,
            onBackClick = onBackClick,
            hasProfileButton = false,
            onProfileClick = {}
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "My Profile",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))


        // Loading

        if (profileRepository.isLoading) {

            CircularProgressIndicator()

            Text("Loading profile...")

        } else if (profileLoaded) {

            // Personal information

            Text(
                text = "Personal information",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = occupation,
                onValueChange = { occupation = it },
                label = { Text("Occupation") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Company") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = linkedinUrl,
                onValueChange = { linkedinUrl = it },
                label = { Text("LinkedIn URL (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )


            Spacer(modifier = Modifier.height(24.dp))


            // Interests

            Text(
                text = "My interests",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Choose between 3 and 5 interests.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "${selectedInterests.size}/5 selected",
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))


            when {

                authController.isLoadingInterests -> {

                    CircularProgressIndicator()

                    Text("Loading interests...")
                }

                authController.interestError != null -> {

                    Text(
                        text = authController.interestError!!,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                authController.availableInterests.isEmpty() -> {

                    Text("No interests available.")
                }

                else -> {

                    authController.availableInterests.forEach { interest ->

                        InterestOption(
                            interest = interest,

                            selected = interest.id in selectedInterests,

                            onClick = {

                                selectedInterests =

                                    if (interest.id in selectedInterests) {

                                        selectedInterests - interest.id

                                    } else if (selectedInterests.size < 5) {

                                        selectedInterests + interest.id

                                    } else {

                                        selectedInterests
                                    }
                            }
                        )
                    }
                }
            }


            Spacer(modifier = Modifier.height(24.dp))


            // Messages

            profileRepository.errorMessage?.let {

                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error
                )
            }

            profileRepository.successMessage?.let {

                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.primary
                )
            }


            Spacer(modifier = Modifier.height(16.dp))


            // Save button

            Button(
                onClick = {

                    profileRepository.updateProfile(
                        name = name,
                        occupation = occupation,
                        company = company,
                        linkedinUrl = linkedinUrl,
                        selectedInterests = selectedInterests.toList()
                    )
                },

                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),

                enabled = !profileRepository.isSaving
            ) {

                if (profileRepository.isSaving) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )

                } else {

                    Text("Save changes")
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "History",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        when {

            isLoadingHistory -> {

                CircularProgressIndicator()

                Text("Loading history...")
            }

            bubbleHistory.isEmpty() -> {

                Text("No history yet. Join some bubbles!")
            }

            bubbleHistory.all { history -> history.members.isEmpty() } -> {
                Text("No history yet. Join some bubbles with other people!")
            }

            else -> {
                bubbleHistory.sortedByDescending { it.joinedAt?.toDate()?.time }.forEach { history ->

                    if (history.members.isNotEmpty())

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Bubble ${history.bubbleId}",
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text(
                                text = "From " +
                                        "${formatTime(history.joinedAt)} to " +
                                        formatTime(history.leftAt)
                            )

                            history.members.forEach { member ->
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
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

fun formatTime(timestamp: Timestamp?): String {

    if (timestamp == null) return "now"

    val formatter = SimpleDateFormat(
        "HH:mm",
        Locale.getDefault()
    )

    return formatter.format(timestamp.toDate())
}