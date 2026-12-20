package com.ecualizador.global

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ecualizador.global.ui.EqualizerScreen
import com.ecualizador.global.ui.theme.EqualizerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EqualizerTheme {
                EqualizerScreen()
            }
        }
    }
}
