
package com.example.bubbleus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight

import com.example.bubbleus.auth.AuthController
import com.example.bubbleus.data.Interest

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    App()
                }
            }
        }
    }
}

@Composable
fun App() {

    val controller = remember {
        AuthController()
    }

    DisposableEffect(controller) {
        onDispose {
            controller.dispose()
        }
    }

    val user = controller.currentUser

    if (user != null) {

        HomeScreen(
            email = user.email ?: "",
            onLogout = {
                controller.logout()
            }
        )

    } else {

        AuthScreen(controller)
    }
}

@Composable
fun AuthScreen(controller: AuthController) {

    var isRegistering by rememberSaveable {
        mutableStateOf(false)
    }

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    var name by rememberSaveable { mutableStateOf("") }
    var occupation by rememberSaveable { mutableStateOf("") }
    var company by rememberSaveable { mutableStateOf("") }
    var linkedinUrl by rememberSaveable { mutableStateOf("") }

    var selectedInterests by remember {
        mutableStateOf(setOf<String>())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = if (isRegistering) "Create account" else "Welcome back",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Email

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // Password

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (isRegistering) {

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Personal information",
                style = MaterialTheme.typography.titleLarge
            )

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

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Select your interests",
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

                controller.isLoadingInterests -> {

                    CircularProgressIndicator()

                    Text("Loading interests...")
                }

                controller.interestError != null -> {

                    Text(
                        text = controller.interestError!!,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                controller.availableInterests.isEmpty() -> {

                    Text("No interests available.")
                }

                else -> {

                    controller.availableInterests.forEach { interest ->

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

        }

        Spacer(modifier = Modifier.height(16.dp))

        controller.errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {

                if (isRegistering) {

                    controller.register(
                        email = email,
                        password = password,
                        name = name,
                        occupation = occupation,
                        company = company,
                        linkedinUrl = linkedinUrl,
                        selectedInterests = selectedInterests.toList()
                    )

                } else {

                    controller.login(
                        email = email,
                        password = password
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !controller.isLoading
        ) {

            if (controller.isLoading) {

                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )

            } else {

                Text(
                    if (isRegistering) "Register" else "Login"
                )
            }
        }

        TextButton(
            onClick = {
                isRegistering = !isRegistering
                controller.clearMessages()
            }
        ) {

            Text(
                if (isRegistering) {
                    "Already have an account? Login"
                } else {
                    "Don't have an account? Register"
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun InterestOption(
    interest: Interest,
    selected: Boolean,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        FilterChip(
            selected = selected,
            onClick = onClick,
            label = {
                Text(interest.name)
            }
        )
    }
}

@Composable
fun HomeScreen(
    email: String,
    onLogout: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "Welcome!",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("You are successfully logged in.")

        Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onLogout
        ) {
            Text("Logout")
        }
    }
}
