package com.example.ui.screens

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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.Purple40
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters
import com.example.utils.TranslationManager

data class ContactSummary(
    val name: String,
    val totalIn: Double,      // credit
    val totalOut: Double,     // debit
    val netBalance: Double,   // positive: they owe us, negative: we owe them
    val transactionCount: Int,
    val lastTransactionTime: Long,
    val isExplicitParty: Boolean = false,
    val mobile: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsLedgerScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPerson: (String) -> Unit,
    onNavigateToSmartEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allTransactions by viewModel.allTransactions.collectAsState()
    val allParties by viewModel.allParties.collectAsState()
    val currentLanguage by TranslationManager.currentLanguage.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showCreatePartyDialog by remember { mutableStateOf(false) }

    // Combine transactions groups with explicit parties records
    val filteredContacts = remember(allTransactions, allParties, searchQuery) {
        val groups = allTransactions.filter { !it.party.isNullOrBlank() }
            .groupBy { it.party!!.trim() }
            .map { (name, txs) ->
                val totalIn = txs.filter { it.type.lowercase() == "credit" }.sumOf { it.amount }
                val totalOut = txs.filter { it.type.lowercase() == "debit" }.sumOf { it.amount }
                val net = totalOut - totalIn
                val partyProfile = allParties.firstOrNull { it.name.trim().equals(name, ignoreCase = true) }
                ContactSummary(
                    name = name,
                    totalIn = totalIn,
                    totalOut = totalOut,
                    netBalance = net,
                    transactionCount = txs.size,
                    lastTransactionTime = txs.maxOfOrNull { it.timestamp } ?: 0L,
                    isExplicitParty = partyProfile != null,
                    mobile = partyProfile?.mobileNumber ?: ""
                )
            }.toMutableList()

        // Append explicit empty parties (who don't have transactions yet but profiles exist)
        for (p in allParties) {
            val exists = groups.any { it.name.equals(p.name.trim(), ignoreCase = true) }
            if (!exists) {
                groups.add(
                    ContactSummary(
                        name = p.name,
                        totalIn = 0.0,
                        totalOut = 0.0,
                        netBalance = 0.0,
                        transactionCount = 0,
                        lastTransactionTime = p.createdAt,
                        isExplicitParty = true,
                        mobile = p.mobileNumber
                    )
                )
            }
        }

        // Search matching
        if (searchQuery.isBlank()) {
            groups.sortedByDescending { it.lastTransactionTime }
        } else {
            groups.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                        it.mobile.contains(searchQuery, ignoreCase = true)
            }.sortedBy { it.name }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = TranslationManager.string("contacts_ledger_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF1D1B20)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_contacts_ledger")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF1D1B20)
                        )
                    }
                },
                actions = {
                    // Create explicit profile shortcut in top right
                    IconButton(onClick = { showCreatePartyDialog = true }, modifier = Modifier.testTag("create_party_topbar")) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add New Party Profile", tint = Purple40)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToSmartEntry("") },
                containerColor = Purple40,
                contentColor = Color.White,
                modifier = Modifier
                    .padding(16.dp)
                    .testTag("add_contact_tx_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Entry")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Search Input Row
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search dynamic contacts or party mobile...",
                        color = Color(0xFF49454F).copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF49454F)
                    )
                },
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("contacts_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple40,
                    unfocusedBorderColor = Color(0xFFCAC4D0),
                    focusedContainerColor = Color(0xFFF7F2FA),
                    unfocusedContainerColor = Color(0xFFF7F2FA)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF3EDF7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Contacts,
                                contentDescription = null,
                                tint = Purple40,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = TranslationManager.string("people_empty"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF1D1B20)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Add a transaction or tap Add New Party Profile icon to begin ledger recordings.",
                            fontSize = 12.sp,
                            color = Color(0xFF49454F),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredContacts, key = { it.name }) { summary ->
                        ContactItemCard(
                            summary = summary,
                            onClick = { onNavigateToPerson(summary.name) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }

    // --- Create Party Dialog ---
    if (showCreatePartyDialog) {
        var pName by remember { mutableStateOf("") }
        var pMobile by remember { mutableStateOf("") }
        var pAddress by remember { mutableStateOf("") }
        var pNotes by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreatePartyDialog = false },
            title = { Text("Add New Party Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (errorMsg != null) {
                        Text(errorMsg!!, color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it; errorMsg = null },
                        label = { Text("Party Name *") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_party_name")
                    )
                    OutlinedTextField(
                        value = pMobile,
                        onValueChange = { pMobile = it },
                        label = { Text("Mobile Number") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_party_mobile")
                    )
                    OutlinedTextField(
                        value = pAddress,
                        onValueChange = { pAddress = it },
                        label = { Text("Address") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_party_address")
                    )
                    OutlinedTextField(
                        value = pNotes,
                        onValueChange = { pNotes = it },
                        label = { Text("Personal Notes") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_party_notes")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pName.trim().isBlank()) {
                            errorMsg = "Party Name is required."
                            return@TextButton
                        }
                        viewModel.createParty(
                            name = pName.trim(),
                            mobile = pMobile.trim(),
                            address = pAddress.trim(),
                            notes = pNotes.trim()
                        )
                        showCreatePartyDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_party")
                ) {
                    Text("Create Profile", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePartyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ContactItemCard(
    summary: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSettled = summary.netBalance == 0.0
    val owerName = summary.name
    
    val (statusLabel, statusColor) = when {
        summary.netBalance > 0.0 -> {
            Pair(
                "${TranslationManager.string("owed_you")}: ${Formatters.formatCurrency(summary.netBalance, "credit", showSign = false)}",
                CreditGreen
            )
        }
        summary.netBalance < 0.0 -> {
            Pair(
                "${TranslationManager.string("you_owe")} ${Formatters.formatCurrency(Math.abs(summary.netBalance), "debit", showSign = false)}",
                DebitRed
            )
        }
        else -> {
            Pair(
                TranslationManager.string("settled"),
                Color(0xFF49454F).copy(alpha = 0.8f)
            )
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("contact_item_card_${summary.name}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ItemBg),
        border = BorderStroke(1.dp, Color(0xFFE7E0EC))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Bubble avatar icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AvatarBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Purple40,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = owerName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF1D1B20)
                    )
                    if (summary.isExplicitParty) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEADDFF), RoundedCornerShape(6.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("PROFILE", fontSize = 8.sp, color = DeepPurpleText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (summary.mobile.isNotBlank()) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(11.dp), tint = Color.Gray)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = summary.mobile,
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = "${summary.transactionCount} transactions",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Ledger settlement status
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = statusLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = statusColor
                )
                
                if (summary.netBalance != 0.0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (summary.netBalance > 0.0) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}
