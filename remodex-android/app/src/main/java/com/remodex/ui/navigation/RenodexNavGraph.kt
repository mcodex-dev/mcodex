package com.remodex.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.remodex.service.push.NotificationNavigationTarget
import com.remodex.ui.screens.ArchivedListScreen
import com.remodex.ui.screens.HomeScreen
import com.remodex.ui.screens.ImagePreviewScreen
import com.remodex.ui.screens.OnboardingScreen
import com.remodex.ui.screens.PaywallScreen
import com.remodex.ui.screens.QRScannerScreen
import com.remodex.ui.screens.SecuritySettingsScreen
import com.remodex.ui.screens.SettingsScreen
import com.remodex.ui.screens.TurnScreen

@Composable
fun RenodexNavGraph(
    navController: NavHostController,
    startDestination: String,
    pendingNotificationTarget: NotificationNavigationTarget? = null,
    onPendingNotificationTargetConsumed: () -> Unit = {},
) {
    LaunchedEffect(pendingNotificationTarget?.route) {
        val target = pendingNotificationTarget ?: return@LaunchedEffect
        navController.navigate(target.route) {
            launchSingleTop = true
        }
        onPendingNotificationTargetConsumed()
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("onboarding") {
            OnboardingScreen(
                onFinish = {
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                },
                onOpenScanner = {
                    navController.navigate("qr_scanner") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        composable("qr_scanner") {
            QRScannerScreen(
                onPairingComplete = {
                    navController.navigate("home") {
                        popUpTo("qr_scanner") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            HomeScreen(
                onThreadSelected = { threadId ->
                    navController.navigate("turn/$threadId")
                },
                onSettingsClick = { navController.navigate("settings") }
            )
        }

        composable(
            route = "turn/{threadId}",
            arguments = listOf(
                navArgument("threadId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val threadId = backStackEntry.arguments?.getString("threadId")!!
            TurnScreen(
                threadId = threadId,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable("settings") {
            SettingsScreen(
                onNavigateUp = { navController.navigateUp() },
                onOpenSecurity = { navController.navigate("security_settings") },
                onOpenPaywall = { navController.navigate("paywall") },
                onOpenArchived = { navController.navigate("archived") },
            )
        }

        composable("archived") {
            ArchivedListScreen(
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable(
            route = "image_preview/{imageUrl}",
            arguments = listOf(
                navArgument("imageUrl") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val imageUrl = backStackEntry.arguments?.getString("imageUrl")!!
            ImagePreviewScreen(
                imageUrl = imageUrl,
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable("paywall") {
            PaywallScreen(
                onPurchaseComplete = { navController.navigateUp() },
                onNavigateUp = { navController.navigateUp() },
            )
        }

        composable("security_settings") {
            SecuritySettingsScreen()
        }
    }
}
