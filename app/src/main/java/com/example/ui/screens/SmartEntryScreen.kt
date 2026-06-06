package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.Manifest
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
import com.example.ui.theme.Purple40
import com.example.ui.theme.NavBg
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import com.example.ui.components.MicButton
import com.example.ui.components.ParsePreview
import com.example.ui.viewmodel.TransactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartEntryScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val text by viewModel.smartEntryText.collectAsState()
    val parsedEntry by viewModel.parsedEntry.collectAsState()
    val confidence by viewModel.confidence.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val voiceError by viewModel.voiceErrorMessage.collectAsState()
    val isEditingId by viewModel.editingTransactionId.collectAsState()

    // Permission launcher for Recording Audio
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        permissionGranted = isGranted
        if (isGranted) {
            viewModel.startListening()
        }
    }

    // Manual override dialog triggers
    var showAmountDialog by remember { mutableStateOf(false) }
    var showTypeDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showPartyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditingId != null) "Edit Transaction" else "Smart Voice Entry",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.clearSmartEntry()
                        onNavigateBack()
                    }) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Go Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.clearSmartEntry()
                    }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear fields")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val scrollState = androidx.compose.foundation.rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Text area input
            TextField(
                value = text,
                onValueChange = { viewModel.onSmartEntryTextChange(it) },
                placeholder = {
                    Text(
                        text = "Describe your transaction, e.g.\n\"Spent 150 for dinner with Ramesh\"\n\"Received 20000 salary from Microsoft\"",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 240.dp)
                    .clip(RoundedCornerShape(16.dp)),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )

            // Voice Speech Recognizer Error view (if setup/permissions fail)
            if (voiceError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = voiceError!!,
                        color = Color(0xFFEF4444),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Realtime Auto Parse Preview component
            ParsePreview(
                parsed = parsedEntry,
                confidence = confidence,
                onAmountClick = { showAmountDialog = true },
                onTypeClick = { showTypeDialog = true },
                onCategoryClick = { showCategoryDialog = true },
                onPartyClick = { showPartyDialog = true }
            )

            // Dynamic mic and save triggers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sound mic control
                MicButton(
                    isRecording = isRecording,
                    onMicClick = {
                        if (isRecording) {
                            viewModel.stopListening()
                        } else {
                            if (permissionGranted) {
                                viewModel.startListening()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                )

                // Submit Button
                val hasAmount = parsedEntry?.amount != null
                Button(
                    onClick = {
                        if (viewModel.saveEntry()) {
                            onNavigateBack()
                        }
                    },
                    enabled = hasAmount && !isRecording,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .padding(start = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditingId != null) "Update Record" else "Save Transaction",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    // --- DIALOGS FOR MANUAL OVERRIDES ---

    // 1. Amount Override Dialog
    if (showAmountDialog) {
        var tempAmount by remember { mutableStateOf(parsedEntry?.amount?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showAmountDialog = false },
            title = { Text("Correct Amount") },
            text = {
                OutlinedTextField(
                    value = tempAmount,
                    onValueChange = { tempAmount = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("Enter correct amount") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = tempAmount.toDoubleOrNull()
                    viewModel.updateParsedAmount(amt)
                    showAmountDialog = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAmountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 2. Type Override Dialog (Credit / Debit)
    if (showTypeDialog) {
        val currentType = parsedEntry?.type ?: TransactionType.DEBIT
        AlertDialog(
            onDismissRequest = { showTypeDialog = false },
            title = { Text("Correct Transaction Type") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updateParsedType(TransactionType.DEBIT)
                                showTypeDialog = false
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = currentType == TransactionType.DEBIT,
                            onClick = {
                                viewModel.updateParsedType(TransactionType.DEBIT)
                                showTypeDialog = false
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Debit (Expense)", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updateParsedType(TransactionType.CREDIT)
                                showTypeDialog = false
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = currentType == TransactionType.CREDIT,
                            onClick = {
                                viewModel.updateParsedType(TransactionType.CREDIT)
                                showTypeDialog = false
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Credit (Income)", color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {}
        )
    }

    // 3. Category Override Picker Dialog
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Select Correct Category") },
            text = {
                Box(modifier = Modifier.height(260.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TransactionCategory.values()) { cat ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (parsedEntry?.category == cat) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateParsedCategory(cat)
                                        showCategoryDialog = false
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(text = cat.emoji, fontSize = 24.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = cat.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // 4. Party Override Dialog
    if (showPartyDialog) {
        val allParties by viewModel.allParties.collectAsState()
        var tempParty by remember { mutableStateOf(parsedEntry?.party ?: "") }
        
        // Filter suggested parties by searching prefix
        val suggestedParties = remember(allParties, tempParty) {
            if (tempParty.isBlank()) {
                allParties.map { it.name }
            } else {
                allParties.filter { it.name.contains(tempParty, ignoreCase = true) }.map { it.name }
            }
        }

        AlertDialog(
            onDismissRequest = { showPartyDialog = false },
            title = { Text("Correct Contact/Party") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempParty,
                        onValueChange = { tempParty = it },
                        placeholder = { Text("Enter name of person/merchant") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("party_entry_field")
                    )

                    if (suggestedParties.isNotEmpty()) {
                        Text("Suggested Matches:", fontSize = 11.sp, color = Purple40, fontWeight = FontWeight.Bold)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 140.dp)
                        ) {
                            suggestedParties.take(4).forEach { partyName ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.updateParsedParty(partyName)
                                            showPartyDialog = false
                                        },
                                    colors = CardDefaults.cardColors(containerColor = NavBg)
                                ) {
                                    Text(
                                        text = partyName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    } else if (tempParty.isNotBlank()) {
                        Text(
                            "New entry. Saving will auto-create details profile for \"$tempParty\".",
                            fontSize = 10.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateParsedParty(tempParty.ifBlank { null })
                    showPartyDialog = false
                }, modifier = Modifier.testTag("confirm_party_btn")) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPartyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
