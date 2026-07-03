package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SavoraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Instantiate central ViewModel with application context automatically
            val model: SavoraViewModel = viewModel()
            val isDarkMode by model.isDarkMode.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "splash",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("splash") {
                        SplashScreen(navController = navController, viewModel = model)
                    }
                    composable("onboarding") {
                        OnboardingScreen(navController = navController, viewModel = model)
                    }
                    composable("home") {
                        HomeView(navController = navController, viewModel = model)
                    }
                    composable("recipe_detail/{recipeId}") { backStackEntry ->
                        val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
                        RecipeDetailScreen(
                            navController = navController,
                            recipeId = recipeId,
                            viewModel = model
                        )
                    }
                    composable("meal_planner") {
                        MealPlannerScreen(navController = navController, viewModel = model)
                    }
                    composable("favorites") {
                        FavoritesScreen(navController = navController, viewModel = model)
                    }
                    composable("analytics") {
                        AnalyticsDashboardScreen(navController = navController, viewModel = model)
                    }
                    composable("settings") {
                        SettingsView(navController = navController, viewModel = model)
                    }
                }
            }
        }
    }
}
