package com.huseyindev.framesafe

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huseyindev.framesafe.ui.FrameSafeRoot
import com.huseyindev.framesafe.ui.MainViewModel
import com.huseyindev.framesafe.ui.theme.FrameSafeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val container = (application as FrameSafeApp).container

        setContent {
            FrameSafeTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.factory(container)
                )
                FrameSafeRoot(
                    viewModel = mainViewModel,
                    container = container
                )
            }
        }
    }
}
