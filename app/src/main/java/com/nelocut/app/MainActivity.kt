package com.nelocut.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nelocut.app.navigation.NeloCutNavHost
import com.nelocut.app.ui.theme.NeloCutTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            NeloCutTheme {
                NeloCutNavHost()
            }
        }
    }
}
