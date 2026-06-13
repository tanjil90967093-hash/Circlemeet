package com.Circle.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.Circle.ui.screens.*

@Composable
fun CircleMeetApp() {
    val navController = rememberNavController()
    
    NavHost(navController = navController, startDestination = "auth") {
        composable("auth") {
            AuthScreen(onLoginSuccess = { isNewUser ->
                if (isNewUser) {
                    navController.navigate("profile_setup") { popUpTo("auth") { inclusive = true } }
                } else {
                    navController.navigate("home") { popUpTo("auth") { inclusive = true } }
                }
            })
        }
        composable("profile_setup") {
            ProfileSetupScreen(onComplete = {
               navController.navigate("home") { popUpTo("profile_setup") { inclusive = true } }
            })
        }
        composable("home") {
            HomeScreen(onJoinMeeting = { code ->
                navController.navigate("pre_join/$code")
            })
        }
        composable("pre_join/{code}") { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code") ?: ""
            PreJoinScreen(
                meetingCode = code,
                onJoin = { navController.navigate("meeting/$code") { popUpTo("pre_join/$code") { inclusive = true } } },
                onBack = { navController.popBackStack() }
            )
        }
        composable("meeting/{code}") { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code") ?: ""
            MeetingRoomScreen(
                meetingCode = code,
                onLeave = { navController.navigate("home") { popUpTo("home") { inclusive = true } } }
            )
        }
    }
}
