package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.DeepBlack
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.Screen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepBlack
                ) {
                    val viewModel: MainViewModel = viewModel()
                    val currentScreen by viewModel.currentScreen.collectAsState()

                    Crossfade(
                        targetState = currentScreen,
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            is Screen.Login -> LoginScreen(viewModel)
                            is Screen.Signup -> SignupScreen(viewModel)
                            is Screen.Main -> MainScreen(viewModel)
                            is Screen.Conversations -> ConversationsScreen(viewModel)
                            is Screen.Chat -> ChatScreen(viewModel, screen.userId)
                            is Screen.AddReel -> AddReelScreen(viewModel)
                            is Screen.AddStory -> AddStoryScreen(viewModel)
                            is Screen.BlockedUsers -> BlockedUsersScreen(viewModel)
                            is Screen.UserProfile -> ProfileView(
                                viewModel = viewModel,
                                userId = screen.userId,
                                onOpenSettings = {}
                            )
                            else -> LoginScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}
