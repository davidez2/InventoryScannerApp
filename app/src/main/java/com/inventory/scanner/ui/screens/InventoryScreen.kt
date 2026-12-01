package com.inventory.scanner.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.inventory.scanner.data.csv.CsvExporter
import com.inventory.scanner.data.model.FilterType
import com.inventory.scanner.ui.components.ConfirmationDialog
import com.inventory.scanner.ui.components.ItemCard
import com.inventory.scanner.ui.components.ItemUpdateBottomSheet
import com.inventory.scanner.ui.components.SessionSummaryCard
import com.inventory.scanner.ui.theme.AccentGreen
import com.inventory.scanner.ui.theme.BackgroundGray
import com.inventory.scanner.ui.theme.PrimaryBlue
import com.inventory.scanner.ui.theme.PrimaryDarkBlue
import com.inventory.scanner.ui.theme.TextPrimary
import com.inventory.scanner.ui.theme.TextSecondary
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeSession by viewModel.activeSession.collectAsState()
    val allItems by viewModel.allItems.collectAsState()
    val filteredItems by viewModel.filteredItems.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val selectedItem by viewModel.selectedItem.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Listen to user messages
    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF Import Launcher
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.importCsvFromUri(it, context.contentResolver)
        }
    }

    // SAF Export Launcher (Save to device)
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let { targetUri ->
            context.contentResolver.openOutputStream(targetUri)?.use { os ->
                viewModel.exportToStream(os)
            }
        }
    }

    // Function to share CSV via Intent
    fun shareCsvFile(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "קובץ מלאי מעודכן - ${file.name}")
            putExtra(
                Intent.EXTRA_TEXT,
                "מצורף קובץ נתוני מלאי מעודכן עם ברקודים (טבוע):\n${file.name}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "שיתוף קובץ מלאי מעודכן"))
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "סורק מלאי - עדכון ברקודים",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryBlue,
                    actionIconContentColor = Color.White,
                    titleContentColor = Color.White
                ),
                actions = {
                    if (activeSession != null) {
                        // Share CSV Button
                        IconButton(onClick = {
                            viewModel.exportForShare(context) { file ->
                                shareCsvFile(file)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "שיתוף במייל"
                            )
                        }

                        // Save CSV to device Button
                        IconButton(onClick = {
                            val defaultName = CsvExporter.generateExportFileName()
                            exportFileLauncher.launch(defaultName)
                        }) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "שמירה במכשיר"
                            )
                        }
                    }

                    // More Menu
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "אפשרויות"
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("טעינת קובץ CSV חדש") },
                            leadingIcon = {
                                Icon(Icons.Default.CloudUpload, contentDescription = null)
                            },
                            onClick = {
                                showMenu = false
                                importFileLauncher.launch(
                                    arrayOf("text/comma-separated-values", "text/csv", "text/plain", "*/*")
                                )
                            }
                        )
                        if (activeSession != null) {
                            DropdownMenuItem(
                                text = { Text("איפוס נתוני סשן") },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    showResetDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        containerColor = BackgroundGray
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (activeSession == null || allItems.isEmpty()) {
                // Empty State
                EmptyStateView(
                    onImportClick = {
                        importFileLauncher.launch(
                            arrayOf("text/comma-separated-values", "text/csv", "text/plain", "*/*")
                        )
                    }
                )
            } else {
                // Main Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // Session progress summary card
                    activeSession?.let { session ->
                        SessionSummaryCard(session = session)
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Search input bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = {
                            Text(
                                text = "חיפוש פריט, תעודה, כתובת, מחסן, ברקוד...",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "נקה",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = Color(0xFFD0D7DE)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Filter Chips: הכל, ממתינים לסריקה, הושלמו
                    val pendingCount = allItems.count { !it.isCompleted }
                    val completedCount = allItems.count { it.isCompleted }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterType == FilterType.ALL,
                            onClick = { viewModel.setFilterType(FilterType.ALL) },
                            label = { Text("הכל (${allItems.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFD1E4FF),
                                selectedLabelColor = PrimaryDarkBlue
                            )
                        )

                        FilterChip(
                            selected = filterType == FilterType.PENDING,
                            onClick = { viewModel.setFilterType(FilterType.PENDING) },
                            label = { Text("ממתינים ($pendingCount)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFFE0B2),
                                selectedLabelColor = Color(0xFFBF360C)
                            )
                        )

                        FilterChip(
                            selected = filterType == FilterType.COMPLETED,
                            onClick = { viewModel.setFilterType(FilterType.COMPLETED) },
                            label = { Text("הושלמו ($completedCount)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFC8E6C9),
                                selectedLabelColor = Color(0xFF1B5E20)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Item List
                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "לא נמצאו פריטים תואמים",
                                style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(
                                items = filteredItems,
                                key = { it.id }
                            ) { item ->
                                ItemCard(
                                    item = item,
                                    onClick = { viewModel.selectItem(item) }
                                )
                            }
                        }
                    }
                }
            }

            // Loading overlay
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }
        }
    }

    // Item Update Bottom Sheet
    selectedItem?.let { item ->
        ItemUpdateBottomSheet(
            item = item,
            sheetState = sheetState,
            hasPrevious = viewModel.hasPreviousItem(),
            hasNext = viewModel.hasNextItem(),
            onSaveBarcode = { newBarcode ->
                viewModel.updateItemBarcode(item.id, newBarcode)
            },
            onNavigatePrevious = {
                viewModel.selectPreviousItem()
            },
            onNavigateNext = {
                viewModel.selectNextItem()
            },
            onDismiss = {
                viewModel.selectItem(null)
            }
        )
    }

    // Reset confirmation dialog
    if (showResetDialog) {
        ConfirmationDialog(
            title = "איפוס נתונים",
            message = "האם אתה בטוח שברצונך לאפס את הנתונים הנוכחיים? כל השינויים שלא יוצאו יאבדו.",
            confirmText = "איפוס",
            dismissText = "ביטול",
            onConfirm = {
                showResetDialog = false
                viewModel.resetSession()
            },
            onDismiss = {
                showResetDialog = false
            }
        )
    }
}

@Composable
private fun EmptyStateView(
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFE3F2FD),
            modifier = Modifier.size(90.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "אין קובץ מלאי פעיל",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "בחר קובץ CSV מהמכשיר כדי להתחיל בסריקת ברקודים ועדכון עמודת טבוע.\nפורמט העמודות הנדרש:\nמחסן, תאור מחסן, תעודה, תאור פריט, טבוע, כתובת",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = TextSecondary,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onImportClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "בחר קובץ CSV מהמכשיר",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
