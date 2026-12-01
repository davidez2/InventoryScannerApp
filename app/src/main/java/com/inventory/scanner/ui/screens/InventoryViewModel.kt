package com.inventory.scanner.ui.screens

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.inventory.scanner.data.model.ExportResult
import com.inventory.scanner.data.model.FilterType
import com.inventory.scanner.data.model.ImportResult
import com.inventory.scanner.data.model.InventoryItem
import com.inventory.scanner.data.model.InventorySession
import com.inventory.scanner.data.repository.InventoryRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.OutputStream

class InventoryViewModel(
    private val repository: InventoryRepository
) : ViewModel() {

    val activeSession: StateFlow<InventorySession?> = repository.activeSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allItems: StateFlow<List<InventoryItem>> = repository.activeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType.asStateFlow()

    private val _selectedItem = MutableStateFlow<InventoryItem?>(null)
    val selectedItem: StateFlow<InventoryItem?> = _selectedItem.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val filteredItems: StateFlow<List<InventoryItem>> = combine(
        allItems,
        _searchQuery,
        _filterType
    ) { items, query, filter ->
        items.filter { item ->
            // Filter by completion status
            val statusMatches = when (filter) {
                FilterType.ALL -> true
                FilterType.PENDING -> !item.isCompleted
                FilterType.COMPLETED -> item.isCompleted
            }
            // Filter by search query
            statusMatches && item.matchesQuery(query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterType(filter: FilterType) {
        _filterType.value = filter
    }

    fun selectItem(item: InventoryItem?) {
        _selectedItem.value = item
    }

    fun selectPreviousItem() {
        val current = _selectedItem.value ?: return
        val currentList = filteredItems.value
        val index = currentList.indexOfFirst { it.id == current.id }
        if (index > 0) {
            _selectedItem.value = currentList[index - 1]
        }
    }

    fun selectNextItem() {
        val current = _selectedItem.value ?: return
        val currentList = filteredItems.value
        val index = currentList.indexOfFirst { it.id == current.id }
        if (index >= 0 && index < currentList.size - 1) {
            _selectedItem.value = currentList[index + 1]
        }
    }

    fun hasPreviousItem(): Boolean {
        val current = _selectedItem.value ?: return false
        val currentList = filteredItems.value
        return currentList.indexOfFirst { it.id == current.id } > 0
    }

    fun hasNextItem(): Boolean {
        val current = _selectedItem.value ?: return false
        val currentList = filteredItems.value
        val index = currentList.indexOfFirst { it.id == current.id }
        return index >= 0 && index < currentList.size - 1
    }

    fun importCsvFromUri(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                var fileName = "inventory.csv"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                }

                contentResolver.openInputStream(uri)?.use { inputStream ->
                    when (val result = repository.importCsv(inputStream, fileName)) {
                        is ImportResult.Success -> {
                            _userMessage.emit("הקובץ '$fileName' נטען בהצלחה (${result.items.size} פריטים)")
                        }
                        is ImportResult.Error -> {
                            _userMessage.emit("שגיאה בטעינת הקובץ: ${result.message}")
                        }
                    }
                } ?: run {
                    _userMessage.emit("לא ניתן לפתוח את הקובץ שנבחר")
                }
            } catch (e: Exception) {
                _userMessage.emit("שגיאה בעת פתיחת הקובץ: ${e.localizedMessage}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateItemBarcode(itemId: Long, barcodeValue: String) {
        viewModelScope.launch {
            val session = activeSession.value ?: return@launch
            repository.updateBarcode(session.id, itemId, barcodeValue)

            // Update selected item in-memory to reflect immediately
            _selectedItem.value?.let { current ->
                if (current.id == itemId) {
                    _selectedItem.value = current.copy(
                        barcodeValue = barcodeValue.trim(),
                        isUpdated = true
                    )
                }
            }
            _userMessage.emit("ברקוד נשמר בהצלחה")
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            repository.resetSession()
            _selectedItem.value = null
            _searchQuery.value = ""
            _userMessage.emit("הנתונים אופסו. ניתן לטעון קובץ חדש.")
        }
    }

    fun exportToStream(outputStream: OutputStream, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                when (val result = repository.exportToStream(outputStream)) {
                    is ExportResult.Success -> {
                        _userMessage.emit("קובץ ${result.fileName} נשמר בהצלחה (${result.rowCount} שורות)")
                        onComplete()
                    }
                    is ExportResult.Error -> {
                        _userMessage.emit("שגיאה בייצוא: ${result.message}")
                    }
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun exportForShare(context: Context, onReadyToShare: (File) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                when (val result = repository.exportToCacheFile(context)) {
                    is ExportResult.Success -> {
                        val file = File(result.filePath)
                        if (file.exists()) {
                            onReadyToShare(file)
                        } else {
                            _userMessage.emit("קובץ הייצוא לא נמצא")
                        }
                    }
                    is ExportResult.Error -> {
                        _userMessage.emit("שגיאה בהכנת קובץ לשיתוף: ${result.message}")
                    }
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    companion object {
        fun provideFactory(repository: InventoryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InventoryViewModel(repository) as T
                }
            }
    }
}
