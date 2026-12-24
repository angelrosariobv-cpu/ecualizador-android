package com.ecualizador.global

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.ecualizador.global.ui.EqualizerScreen
import com.ecualizador.global.ui.theme.EqualizerTheme
import com.ecualizador.global.ui.theme.paletteAt

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: EqualizerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[EqualizerViewModel::class.java]
        setContent {
            val paletteIndex by viewModel.paletteIndex.collectAsState()
            EqualizerTheme(palette = paletteAt(paletteIndex)) {
                EqualizerScreen(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Cada vez que la app pasa a primer plano se elige una paleta distinta.
        viewModel.randomizePalette()
    }

    override fun onStop() {
        super.onStop()
        viewModel.syncIcon()
    }
}
