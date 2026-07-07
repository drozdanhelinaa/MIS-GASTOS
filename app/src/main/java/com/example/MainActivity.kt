package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.database.AppDatabase
import com.example.repository.GastoRepository
import com.example.ui.GastoViewModel
import com.example.ui.GastoViewModelFactory
import com.example.ui.MainAppContainer
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize local SQLite Room Database
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)

        // 2. Initialize repository coordinating Room and cloud operations
        val repository = GastoRepository(database)

        // 3. Initialize viewmodel
        val viewModel = ViewModelProvider(
            this,
            GastoViewModelFactory(repository)
        )[GastoViewModel::class.java]

        setContent {
            MyApplicationTheme {
                MainAppContainer(viewModel = viewModel)
            }
        }
    }
}
