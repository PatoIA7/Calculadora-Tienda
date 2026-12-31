package com.patoia.calculadoratienda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.patoia.calculadoratienda.data.local.AppDatabase
import com.patoia.calculadoratienda.data.local.ThemePreferences
import com.patoia.calculadoratienda.data.repository.CalculationRepository
import com.patoia.calculadoratienda.ui.screens.CalculatorScreen
import com.patoia.calculadoratienda.ui.theme.CalculadoraTiendaTheme
import com.patoia.calculadoratienda.ui.viewmodel.CalculatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = CalculationRepository(database.calculationDao())
        val themePreferences = ThemePreferences(applicationContext)
        val factory = CalculatorViewModel.Factory(repository, themePreferences)

        setContent {
            val viewModel: CalculatorViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CalculadoraTiendaTheme(themeMode = uiState.themeMode) {
                CalculatorScreen(viewModel = viewModel)
            }
        }
    }
}
