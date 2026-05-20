package com.project24itb156.gglens.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.project24itb156.gglens.screens.CameraScreen
import com.project24itb156.gglens.screens.ResultScreen
import com.project24itb156.gglens.viewmodel.LensViewModel

object Routes {
    const val CAMERA = "camera"
    const val RESULT = "result"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val viewModel: LensViewModel = viewModel()

    NavHost(navController = navController, startDestination = Routes.CAMERA) {
        composable(Routes.CAMERA) {
            CameraScreen(
                viewModel = viewModel,
                onImageCaptured = {
                    navController.navigate(Routes.RESULT)
                }
            )
        }
        composable(Routes.RESULT) {
            ResultScreen(
                viewModel = viewModel,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
