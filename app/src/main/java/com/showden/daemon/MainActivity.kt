package com.showden.daemon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.showden.daemon.ui.DaemonAppRoot
import com.showden.daemon.ui.DaemonViewModel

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
