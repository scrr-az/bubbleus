package com.example.bubbleus

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bubbleus.auth.AuthController
import com.example.bubbleus.data.repository.ProfileRepository
import com.example.bubbleus.ui.screen.AuthScreen
import com.example.bubbleus.ui.screen.BubbleScreen
import com.example.bubbleus.ui.screen.HomeScreen
import com.example.bubbleus.ui.screen.ProfileScreen
import com.example.bubbleus.ui.viewmodel.BubbleViewModel
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation() {

    val controller = remember {
        AuthController()
    }

    DisposableEffect(controller) {
        onDispose {
            controller.dispose()
        }
    }

    val bubbleViewModel = remember {
        BubbleViewModel()
    }

    val navController = rememberNavController()
    val user = controller.currentUser

    // after failure (because user is not logged in, thus it fails trying to get the user id),
    // reload the observers when the user logs in
    LaunchedEffect(user?.uid) {

        if (user != null) {
            bubbleViewModel.startObserving()
        } else {
            bubbleViewModel.stopObserving()
        }
    }

    val profileRepository = ProfileRepository()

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
                navController
            )
        }

        composable("bubble/{bubbleId}") { backStackEntry ->

            val bubbleId = backStackEntry.arguments
                ?.getString("bubbleId")

            if (bubbleId != null) {
                BubbleScreen(bubbleId = bubbleId, navController, bubbleViewModel)
            }
        }

        composable("profile") {
            ProfileScreen(
                authController = controller,
                profileRepository = profileRepository,
                onBackClick = { navController.navigate("home")}
            )
        }
    }
}