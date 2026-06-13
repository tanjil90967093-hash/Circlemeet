package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Splash : Screen("splash", "Splash", Icons.Default.Home)
    object Onboarding : Screen("onboarding", "Welcome", Icons.Default.Home)
    object Auth : Screen("auth", "Auth", Icons.Default.Home)
    object Home : Screen("home", "Home", Icons.Default.Home)
    object JoinInput : Screen("join_input", "Join", Icons.Default.Home)
    object PreJoin : Screen("prejoin/{code}", "Ready to Join", Icons.Default.Home) {
        fun createRoute(code: String) = "prejoin/$code"
    }
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object MeetingRoom : Screen("meeting_room/{code}", "Meeting", Icons.Default.Home) {
        fun createRoute(code: String) = "meeting_room/$code"
    }
}

val BottomNavScreens = listOf(Screen.Home, Screen.Settings)

@Composable
fun CircleMeetApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomNav = currentDestination?.route in BottomNavScreens.map { it.route }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomNav,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NavigationBar {
                    BottomNavScreens.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Splash.route) { SplashScreen(onNavigate = { navController.navigate(Screen.Auth.route) { popUpTo(Screen.Splash.route) { inclusive = true } } }) }
            composable(Screen.Auth.route) { AuthScreen(onLoginSuccess = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Auth.route) { inclusive = true } } }) }
            composable(Screen.Home.route) { 
                HomeScreen(
                    onNewMeeting = { 
                        val randomCode = ('a'..'z').shuffled().take(9).joinToString("").chunked(3).joinToString("-")
                        navController.navigate(Screen.PreJoin.createRoute(randomCode))
                    },
                    onJoinMeeting = { 
                        navController.navigate(Screen.JoinInput.route)
                    }
                ) 
            }
            composable(Screen.JoinInput.route) { JoinInputScreen(onNext = { code -> navController.navigate(Screen.PreJoin.createRoute(code)) }, onBack = { navController.popBackStack() }) }
            composable(Screen.PreJoin.route) { backStackEntry ->
                val code = backStackEntry.arguments?.getString("code") ?: ""
                PreJoinScreen(code = code, onJoin = { navController.navigate(Screen.MeetingRoom.createRoute(code)) {
                    popUpTo(Screen.Home.route)
                } }, onBack = { navController.popBackStack() }) 
            }
            composable(Screen.Settings.route) { SettingsScreen() }
            composable(Screen.MeetingRoom.route) { backStackEntry ->
                val code = backStackEntry.arguments?.getString("code") ?: ""
                MeetingRoomScreen(meetingCode = code, onEndMeeting = { navController.popBackStack(Screen.Home.route, false) }) 
            }
        }
    }
}
