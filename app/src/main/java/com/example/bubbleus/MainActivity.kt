
package com.example.bubbleus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment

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


