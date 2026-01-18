package com.tyson.milio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.tyson.milio.navigation.MilioNavigation
import com.tyson.milio.ui.theme.MilioTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check if launched as home screen launcher
        val isLauncher = intent?.categories?.contains(Intent.CATEGORY_HOME) == true

        setContent {
            MilioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MilioNavigation(isLauncher = isLauncher)
                }
            }
        }
    }

    // Override back press when used as launcher to prevent exiting
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val isLauncher = intent?.categories?.contains(Intent.CATEGORY_HOME) == true
        if (isLauncher) {
            // Don't allow back press to exit when used as launcher
            // This is the expected behavior for a home screen launcher
        } else {
            super.onBackPressed()
        }
    }
}
