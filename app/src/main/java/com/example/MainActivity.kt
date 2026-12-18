package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.DaemonAppRoot
import com.example.ui.DaemonViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DaemonViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DaemonAppRoot(viewModel = viewModel)
        }
    }
}
