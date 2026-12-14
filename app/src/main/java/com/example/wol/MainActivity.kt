package com.example.wol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.wol.ui.main.MainScreen
import com.example.wol.ui.main.MainViewModel
import com.example.wol.ui.theme.WolTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as WolApplication).container

        setContent {
            WolTheme {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.provideFactory(
                        repository = appContainer.repository,
                        appContext = applicationContext
                    )
                )
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
