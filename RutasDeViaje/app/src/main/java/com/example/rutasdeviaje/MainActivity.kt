package com.example.rutasdeviaje

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.rutasdeviaje.data.StorageRepository
import com.example.rutasdeviaje.ui.TravelDiaryApp
import com.example.rutasdeviaje.ui.theme.RutasDeViajeTheme
import com.example.rutasdeviaje.viewmodel.TravelDiaryViewModel

class MainActivity : ComponentActivity() {

    // El ViewModel sobreviu als canvis de configuració (rotació) i rep el repositori per constructor.
    private val viewModel: TravelDiaryViewModel by viewModels {
        TravelDiaryViewModel.factory(StorageRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RutasDeViajeTheme {
                TravelDiaryApp(viewModel)
            }
        }
    }
}
