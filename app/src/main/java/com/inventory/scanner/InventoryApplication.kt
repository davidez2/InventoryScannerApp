package com.inventory.scanner

import android.app.Application
import com.inventory.scanner.data.local.InventoryDatabase
import com.inventory.scanner.data.repository.InventoryRepository

class InventoryApplication : Application() {

    val database: InventoryDatabase by lazy {
        InventoryDatabase.getDatabase(this)
    }

    val repository: InventoryRepository by lazy {
        InventoryRepository(database.inventoryDao())
    }

    override fun onCreate() {
        super.onCreate()
    }
}
