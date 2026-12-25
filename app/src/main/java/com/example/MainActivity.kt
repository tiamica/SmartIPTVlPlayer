package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.NovaTvApp
import com.example.ui.theme.NovaTvTheme
import com.example.ui.viewmodel.NovaTvViewModel

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        appContainer = AppContainer(applicationContext)

        setContent {
            NovaTvTheme {
                val viewModel: NovaTvViewModel = viewModel(
                    factory = NovaTvViewModel.factory(appContainer.repository)
                )
                NovaTvApp(
                    viewModel = viewModel,
                    httpClient = appContainer.httpClient
                )
            }
        }
    }
}
