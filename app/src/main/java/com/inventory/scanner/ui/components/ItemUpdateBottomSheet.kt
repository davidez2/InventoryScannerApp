package com.inventory.scanner.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.inventory.scanner.data.model.InventoryItem
import com.inventory.scanner.ui.theme.AccentGreen
import com.inventory.scanner.ui.theme.PrimaryBlue
import com.inventory.scanner.ui.theme.TextPrimary
import com.inventory.scanner.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemUpdateBottomSheet(
    item: InventoryItem,
    sheetState: SheetState,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onSaveBarcode: (barcode: String) -> Unit,
    onNavigatePrevious: () -> Unit,
    onNavigateNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var barcodeInput by remember(item.id) { mutableStateOf(item.barcodeValue) }
    // Open camera by default if item has no barcode yet; otherwise start closed
    var showCameraScanner by remember(item.id) { mutableStateOf(item.barcodeValue.isBlank()) }
    var lastScannedFeedback by remember(item.id) { mutableStateOf<String?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = Color.White,
        modifier = modifier.imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header: Title and Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "עדכון פריט וטבוע",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        text = "פריט #${item.rowIndex + 1}",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "סגור",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Item Details Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8F9FA),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = item.itemDescription.ifBlank { "(ללא תיאור פריט)" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = Color(0xFFEEEEEE))
                    Spacer(modifier = Modifier.height(8.dp))

                    DetailRow(label = "תעודה:", value = item.documentNumber)
                    DetailRow(label = "כתובת (מיקום):", value = item.address)
                    val whText = if (item.warehouseDesc.isNotBlank()) {
                        "${item.warehouse} (${item.warehouseDesc})"
                    } else {
                        item.warehouse
                    }
                    DetailRow(label = "מחסן:", value = whText)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // PROMINENT BARCODE FIELD (SHOWS SCANNED BARCODE IMMEDIATELY)
            Text(
                text = "ערך טבוע (ברקוד / מספר סידורי):",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = barcodeInput,
                onValueChange = {
                    barcodeInput = it
                    lastScannedFeedback = null
                },
                placeholder = { Text("סרוק ברקוד במצלמה או הקלד ידנית...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = if (barcodeInput.isNotBlank()) AccentGreen else TextSecondary
                    )
                },
                trailingIcon = {
                    if (barcodeInput.isNotBlank()) {
                        IconButton(onClick = {
                            barcodeInput = ""
                            lastScannedFeedback = null
                        }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "נקה",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onSaveBarcode(barcodeInput)
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFF1F8E9),
                    unfocusedContainerColor = if (barcodeInput.isNotBlank()) Color(0xFFF1F8E9) else Color.White,
                    focusedBorderColor = AccentGreen,
                    unfocusedBorderColor = if (barcodeInput.isNotBlank()) AccentGreen else Color(0xFFD0D7DE)
                )
            )

            // Scanned feedback badge
            lastScannedFeedback?.let { scannedCode ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFE8F5E9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ברקוד נסרק בהצלחה: $scannedCode",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Camera Toggle / Scan Button
            Button(
                onClick = { showCameraScanner = !showCameraScanner },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showCameraScanner) Color(0xFF757575) else PrimaryBlue
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    imageVector = if (showCameraScanner) Icons.Default.Close else Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (showCameraScanner) "סגור מצלמה" else "📷 סרוק ברקוד במצלמה",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Camera Viewport
            AnimatedVisibility(visible = showCameraScanner) {
                Column {
                    if (hasCameraPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            CameraBarcodeScanner(
                                modifier = Modifier.fillMaxWidth(),
                                isScanningEnabled = showCameraScanner,
                                onBarcodeScanned = { scannedCode ->
                                    // 1. Populate the barcode field
                                    barcodeInput = scannedCode
                                    lastScannedFeedback = scannedCode

                                    // 2. CLOSE THE CAMERA IMMEDIATELY
                                    showCameraScanner = false

                                    // 3. Save barcode automatically
                                    onSaveBarcode(scannedCode)

                                    Toast.makeText(
                                        context,
                                        "ברקוד $scannedCode נסרק ונשמר בהצלחה",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF3E0),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "נדרשת הרשאת מצלמה לסריקת ברקודים",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE65100))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                                ) {
                                    Text("הפעל מצלמה")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons: Save, Next, Previous
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Save button
                Button(
                    onClick = {
                        onSaveBarcode(barcodeInput)
                        Toast.makeText(context, "נשמר בהצלחה", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "שמור",
                        fontWeight = FontWeight.Bold
                    )
                }

                // Previous item button
                OutlinedButton(
                    onClick = onNavigatePrevious,
                    enabled = hasPrevious,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForward, // RTL: forward is previous
                        contentDescription = "הקודם",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("הקודם")
                }

                // Next item button
                OutlinedButton(
                    onClick = onNavigateNext,
                    enabled = hasNext,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("הבא")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowBack, // RTL: back is next
                        contentDescription = "הבא",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            ),
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Normal,
                color = TextPrimary
            )
        )
    }
}
