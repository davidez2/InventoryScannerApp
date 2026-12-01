package com.inventory.scanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.inventory.scanner.ui.screens.InventoryScreen
import com.inventory.scanner.ui.screens.InventoryViewModel
import com.inventory.scanner.ui.theme.InventoryScannerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: InventoryViewModel by viewModels {
        val app = application as InventoryApplication
        InventoryViewModel.provideFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InventoryScannerTheme {
                InventoryScreen(viewModel = viewModel)
            }
        }
    }
}
