package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.di.M10ViewModelFactory
import com.example.security.configureAppCheck
import com.example.ui.navigation.M10AppShell
import com.example.ui.theme.M10Theme
import com.example.ui.viewmodel.M10AiViewModel
import com.example.ui.viewmodel.M10MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val appContainer = (application as M10Application).container
        val factory = M10ViewModelFactory(appContainer)

        setContent {
            M10Theme {
                val mainViewModel: M10MainViewModel = viewModel(factory = factory)
                val aiViewModel: M10AiViewModel = viewModel(factory = factory)
                M10AppShell(
                    mainViewModel = mainViewModel,
                    aiViewModel = aiViewModel
                )
            }
        }
    }
}
