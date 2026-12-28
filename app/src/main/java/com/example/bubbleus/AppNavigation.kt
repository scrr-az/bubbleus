package com.example.bubbleus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bubbleus.auth.AuthController
import com.example.bubbleus.data.repository.BubbleRepository
import com.example.bubbleus.ui.screen.AuthScreen
import com.example.bubbleus.ui.screen.BubbleScreen
import com.example.bubbleus.ui.screen.HomeScreen
import com.example.bubbleus.ui.viewmodel.BubbleViewModel
import kotlinx.coroutines.launch

@Composable
fun AppNavigation() {
    val bubbleViewModel = remember {
        BubbleViewModel()
    }

    val controller = remember {
        AuthController()
    }

    DisposableEffect(controller) {
        onDispose {
            controller.dispose()
        }
    }

    val navController = rememberNavController()
    val user = controller.currentUser

    NavHost(
        navController = navController,
        startDestination = if (user != null) "home" else "auth"
    ) {

        composable("auth") {
            AuthScreen(controller)
        }

        composable("home") {

            val scope = rememberCoroutineScope()

            HomeScreen(
                bubbleViewModel,
                onLogout = {
                    scope.launch {
                        controller.logout()

                        navController.navigate("auth") {
                            popUpTo(0) {
                                inclusive = true
                            }
                        }
                    }
                },
                onBubbleClick = { bubbleId ->
                    navController.navigate("bubble/$bubbleId")
                }
            )
        }

        composable("bubble/{bubbleId}") { backStackEntry ->

            val bubbleId = backStackEntry.arguments
                ?.getString("bubbleId")

            if (bubbleId != null) {
                BubbleScreen(bubbleId = bubbleId)
            }
        }
    }
}