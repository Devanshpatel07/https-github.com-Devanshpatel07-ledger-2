package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.TransactionEntity
import com.example.ui.components.TransactionRow
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.Purple40
import com.example.ui.theme.Purple80
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters
import com.example.utils.TranslationManager
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    personName: String,
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSmartEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allTransactions by viewModel.allTransactions.collectAsState()
    val allParties by viewModel.allParties.collectAsState()
    val selectedTransactionId by viewModel.selectedTransactionId.collectAsState()
    val editingTransactionId by viewModel.editingTransactionId.collectAsState()
    val cleanName = personName.trim()

    // Match explicit party profile
    val partyProfile = remember(allParties, cleanName) {
        allParties.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }
    }

    // Filter transactions associated with this contact
    val personTransactions = remember(allTransactions, cleanName) {
        allTransactions.filter { it.party?.trim().equals(cleanName, ignoreCase = true) }
    }

    // Ledger balances calculations
    val (totalIn, totalOut, netBalance) = remember(personTransactions) {
        val pin = personTransactions.filter { it.type.lowercase() == "credit" }.sumOf { it.amount }
        val pout = personTransactions.filter { it.type.lowercase() == "debit" }.sumOf { it.amount }
        Triple(pin, pout, pout - pin)
    }

    var showSettleDialog by remember { mutableStateOf(false) }
    var showPartyDialog by remember { mutableStateOf(false) }
    var isEditPartyMode by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = TranslationManager.string("person_ledger_title").format(cleanName),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF1D1B20)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_person_detail")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = TranslationManager.string("back"),
                            tint = Color(0xFF1D1B20)
                        )
                    }
                },
                actions = {
                    // Party Management action menu
                    if (partyProfile != null) {
                        IconButton(onClick = { 
                            isEditPartyMode = true
                            showPartyDialog = true 
                        }, modifier = Modifier.testTag("edit_party_profile")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Party Profile Settings", tint = Purple40)
                        }
                        IconButton(onClick = { 
                            viewModel.deleteParty(partyProfile)
                        }, modifier = Modifier.testTag("delete_party_profile")) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Profile", tint = Color.Red.copy(alpha = 0.8f))
                        }
                    } else {
                        // Create profile directly
                        IconButton(onClick = { 
                            isEditPartyMode = false
                            showPartyDialog = true 
                        }, modifier = Modifier.testTag("create_party_profile")) {
                            Icon(Icons.Default.Add, contentDescription = "Create Profile", tint = Purple40)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            
            // Hero card showing net outstanding balance with contact
            item {
                PersonBannerCard(
                    name = cleanName,
                    netBalance = netBalance,
                    totalIn = totalIn,
                    totalOut = totalOut
                )
            }

            // Dynamic Party Details block (phone, location markers)
            item {
                if (partyProfile != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ItemBg),
                        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("PARTY CONTACT INFO & PROFILE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Purple40)
                            
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (partyProfile.mobileNumber.isNotBlank()) partyProfile.mobileNumber else "No Phone Registered",
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (partyProfile.mobileNumber.isNotBlank()) {
                                    TextButton(onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${partyProfile.mobileNumber}"))
                                        context.startActivity(intent)
                                    }) {
                                        Text("CALL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Map, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (partyProfile.address.isNotBlank()) partyProfile.address else "No Address Registered",
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (partyProfile.address.isNotBlank()) {
                                    TextButton(onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(partyProfile.address)}"))
                                        context.startActivity(intent)
                                    }) {
                                        Text("MAP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (partyProfile.notes.isNotBlank()) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Profile Notes", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                                        Text(partyProfile.notes, fontSize = 12.sp, color = Color.DarkGray)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedCard(
                        modifier = Modifier.clickable { 
                            isEditPartyMode = false
                            showPartyDialog = true 
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PersonOutline, contentDescription = null, tint = Purple40)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("No dynamic profile for this party", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Click here to add phone number, address details, and custom ledger notes.", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }

            // Action Button bar for Settle and Add Entry
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick Settle Balance Button
                    OutlinedButton(
                        onClick = { showSettleDialog = true },
                        enabled = netBalance != 0.0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Purple40,
                            disabledContentColor = Color(0xFF49454F).copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, if (netBalance != 0.0) Purple40 else Color(0xFFCAC4D0)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settle_person_button")
                    ) {
                        Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationManager.string("quick_settle"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Add Entry directly
                    Button(
                        onClick = {
                            viewModel.clearSmartEntry()
                            viewModel.updateParsedParty(cleanName)
                            viewModel.onSmartEntryTextChange("")
                            onNavigateToSmartEntry()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple40),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_item_for_person_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TranslationManager.string("smart_entry"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Chronological Ledger list Header
            item {
                Text(
                    text = "LEDGER ENTRIES RECORD HIGHLIGHTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF49454F),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                )
            }

            if (personTransactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = Color(0xFFCAC4D0), modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No entries recorded yet", color = Color(0xFF49454F), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else {
                items(personTransactions, key = { it.id }) { tx ->
                    val isHighlighted = tx.id == selectedTransactionId || tx.id == editingTransactionId
                    TransactionRow(
                        transaction = tx,
                        onClick = {
                            viewModel.selectTransaction(tx.id)
                            onNavigateToDetail(tx.id)
                        },
                        isHighlighted = isHighlighted,
                        onDeleteClick = {
                            viewModel.deleteTransaction(tx)
                            android.widget.Toast.makeText(context, "Transaction deleted successfully", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // --- Settle Confirmation Dialog ---
    if (showSettleDialog) {
        val absoluteAmt = Math.abs(netBalance)
        val oppositeType = if (netBalance > 0.0) "credit" else "debit"
        
        AlertDialog(
            onDismissRequest = { showSettleDialog = false },
            title = { 
                Text(TranslationManager.string("settle_confirm_title").format(cleanName)) 
            },
            text = { 
                Text(
                    TranslationManager.string("settle_confirm_body")
                        .format(Formatters.formatCurrency(absoluteAmt, oppositeType, showSign = true), cleanName, cleanName)
                ) 
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val type = if (netBalance > 0.0) "credit" else "debit"
                        val newTx = TransactionEntity(
                            id = UUID.randomUUID().toString(),
                            timestamp = now,
                            amount = absoluteAmt,
                            type = type,
                            category = "transfer",
                            party = cleanName,
                            notes = "Settled account ledger with $cleanName",
                            createdAt = now,
                            updatedAt = now
                        )
                        viewModel.insertTransaction(newTx)
                        showSettleDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Purple40),
                    modifier = Modifier.testTag("confirm_settle_confirm")
                ) {
                    Text(TranslationManager.string("dialog_confirm"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettleDialog = false }) {
                    Text(TranslationManager.string("dialog_cancel"))
                }
            }
        )
    }

    // --- Create / Edit Party Profile Dialog ---
    if (showPartyDialog) {
        var pMobile by remember { mutableStateOf(partyProfile?.mobileNumber ?: "") }
        var pAddress by remember { mutableStateOf(partyProfile?.address ?: "") }
        var pNotes by remember { mutableStateOf(partyProfile?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showPartyDialog = false },
            title = { Text(if (isEditPartyMode) "Update Party Profile" else "Add Party Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = cleanName,
                        onValueChange = {},
                        label = { Text("Name (ReadOnly)") },
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pMobile,
                        onValueChange = { pMobile = it },
                        label = { Text("Mobile Number") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("party_mobile_input")
                    )
                    OutlinedTextField(
                        value = pAddress,
                        onValueChange = { pAddress = it },
                        label = { Text("Address") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("party_address_input")
                    )
                    OutlinedTextField(
                        value = pNotes,
                        onValueChange = { pNotes = it },
                        label = { Text("Administrative Notes") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("party_notes_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isEditPartyMode && partyProfile != null) {
                            viewModel.updateParty(
                                id = partyProfile.id,
                                name = cleanName,
                                mobile = pMobile.trim(),
                                address = pAddress.trim(),
                                notes = pNotes.trim()
                            )
                        } else {
                            viewModel.createParty(
                                name = cleanName,
                                mobile = pMobile.trim(),
                                address = pAddress.trim(),
                                notes = pNotes.trim()
                            )
                        }
                        showPartyDialog = false
                    },
                    modifier = Modifier.testTag("apply_party_profile")
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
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

@Composable
fun PersonBannerCard(
    name: String,
    netBalance: Double,
    totalIn: Double,
    totalOut: Double,
    modifier: Modifier = Modifier
) {
    val (statusMsg, statusColor, amountLabel) = when {
        netBalance > 0.0 -> {
            Triple(
                "${TranslationManager.string("owed_you")} (${name.uppercase()} OWES YOU)",
                CreditGreen,
                Formatters.formatCurrency(netBalance, "credit", showSign = false)
            )
        }
        netBalance < 0.0 -> {
            Triple(
                "${TranslationManager.string("you_owe")} (${name.uppercase()} GETS FROM YOU)",
                DebitRed,
                Formatters.formatCurrency(Math.abs(netBalance), "debit", showSign = false)
            )
        }
        else -> {
            Triple(
                TranslationManager.string("settled"),
                Color(0xFF49454F).copy(alpha = 0.8f),
                Formatters.formatCurrency(0.0, "debit", showSign = false)
            )
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ItemBg),
        border = BorderStroke(1.dp, Color(0xFFE7E0EC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AvatarBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Purple40
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = name,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color(0xFF1D1B20)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = statusMsg.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                letterSpacing = 1.sp
            )

            Text(
                text = amountLabel,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOTAL ADVANCED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.5.sp)
                    Text(Formatters.formatCurrency(totalOut, "debit", showSign = false), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DebitRed)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOTAL RECEIVED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.5.sp)
                    Text(Formatters.formatCurrency(totalIn, "credit", showSign = false), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CreditGreen)
                }
            }
        }
    }
}
