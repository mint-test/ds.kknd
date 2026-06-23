package com.example.deepseekbalance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.example.deepseekbalance.navigation.NavGraph
import com.example.deepseekbalance.ui.apikey.ApiKeyViewModel
import com.example.deepseekbalance.ui.history.HistoryViewModel
import com.example.deepseekbalance.ui.home.HomeViewModel
import com.example.deepseekbalance.ui.theme.DeepSeekBalanceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DeepSeekBalanceApp
        val repository = app.repository
        val historyRepository = app.historyRepository

        setContent {
            DeepSeekBalanceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.Factory(repository)
                    )
                    val apiKeyViewModel: ApiKeyViewModel = viewModel(
                        factory = ApiKeyViewModel.Factory(repository)
                    )
                    val historyViewModel: HistoryViewModel = viewModel(
                        factory = HistoryViewModel.Factory(historyRepository)
                    )

                    NavGraph(
                        navController = navController,
                        homeViewModel = homeViewModel,
                        apiKeyViewModel = apiKeyViewModel,
                        historyViewModel = historyViewModel
                    )
                }
            }
        }
    }
}
