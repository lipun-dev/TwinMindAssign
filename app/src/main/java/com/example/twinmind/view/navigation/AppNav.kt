package com.example.twinmind.view.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.twinmind.view.screens.IntegratedMeetingScreen
import com.example.twinmind.view.screens.TwinMindDashboardScreen
import com.example.twinmind.viewModel.RecordingViewModel

@Composable
fun AppNav(viewModel: RecordingViewModel = hiltViewModel()) {

    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "dashboard") {


        composable("meeting") {
            IntegratedMeetingScreen {
                navController.popBackStack()
            }
        }


        composable("dashboard") {
            TwinMindDashboardScreen(
                onCaptureNotesClick = {
                    navController.navigate("meeting")
                    viewModel.startRecording()
                }
            )
        }
    }

}