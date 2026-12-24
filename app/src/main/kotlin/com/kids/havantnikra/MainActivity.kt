package com.kids.havantnikra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kids.havantnikra.ui.AppNavGraph
import com.kids.havantnikra.ui.theme.HavantNikraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as HavantNikraApp).container
        setContent {
            HavantNikraTheme {
                AppNavGraph(repository = appContainer.repository)
            }
        }
    }
}
