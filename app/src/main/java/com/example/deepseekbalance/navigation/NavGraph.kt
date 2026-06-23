package com.example.deepseekbalance.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.deepseekbalance.ui.apikey.ApiKeyScreen
import com.example.deepseekbalance.ui.apikey.ApiKeyViewModel
import com.example.deepseekbalance.ui.history.HistoryScreen
import com.example.deepseekbalance.ui.history.HistoryViewModel
import com.example.deepseekbalance.ui.home.HomeScreen
import com.example.deepseekbalance.ui.home.HomeViewModel

object Routes {
    const val HOME = "home"
    const val API_KEY = "apikey"
    const val HISTORY = "history"
}

@Composable
fun NavGraph(
    navController: NavHostController,
    homeViewModel: HomeViewModel,
    apiKeyViewModel: ApiKeyViewModel,
    historyViewModel: HistoryViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToApiKey = {
                    navController.navigate(Routes.API_KEY)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.HISTORY)
                }
            )
        }
        composable(Routes.API_KEY) {
            ApiKeyScreen(
                viewModel = apiKeyViewModel,
                onNavigateBack = {
                    homeViewModel.refresh()
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(
                viewModel = historyViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
