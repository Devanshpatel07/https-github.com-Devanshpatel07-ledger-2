package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.PartyEntity
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters
import com.example.utils.TranslationManager
import com.example.utils.translate
import java.util.UUID

data class ContactSummary(
    val name: String,
    val totalIn: Double,      // credit
    val totalOut: Double,     // debit
    val netBalance: Double,   // outstanding: debit minus credit
    val transactionCount: Int,
    val lastTransactionTime: Long,
    val isExplicitParty: Boolean = false,
    val mobile: String = ""
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ContactsLedgerScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPerson: (String) -> Unit,
    onNavigateToSmartEntry: (String) -> Unit,
    onNavigateToPhotoScan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allTransactions by viewModel.allTransactions.collectAsState()
    val allParties by viewModel.allParties.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("recent") } // "recent", "name", "balance"
    var showCreatePartyDialog by remember { mutableStateOf(false) }

    // Dialog trigger states for edit and delete on each card
    var editingPartyProfile by remember { mutableStateOf<PartyEntity?>(null) }
    var partyToDelete by remember { mutableStateOf<PartyEntity?>(null) }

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
        val matched = if (searchQuery.isBlank()) {
            groups
        } else {
            groups.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.mobile.contains(searchQuery, ignoreCase = true)
            }
        }
        matched
    }

    // Sort matching contacts
    val sortedContacts = remember(filteredContacts, sortBy) {
        when (sortBy) {
            "name" -> filteredContacts.sortedBy { it.name.lowercase() }
            "balance" -> filteredContacts.sortedByDescending { Math.abs(it.netBalance) }
            else -> filteredContacts.sortedByDescending { it.lastTransactionTime }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = TranslationManager.string("contacts_ledger_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_contacts_ledger")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCreatePartyDialog = true }, modifier = Modifier.testTag("create_party_topbar")) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add New Party Profile", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToSmartEntry("") },
                containerColor = MaterialTheme.colorScheme.primary,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("contacts_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                singleLine = true
            )

            // Sorting Sticky Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortBy == "recent",
                    onClick = { sortBy = "recent" },
                    label = { Text("Recent Date", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { if (sortBy == "recent") Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                )

                FilterChip(
                    selected = sortBy == "name",
                    onClick = { sortBy = "name" },
                    label = { Text("Alphabetical Name", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { if (sortBy == "name") Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                )

                FilterChip(
                    selected = sortBy == "balance",
                    onClick = { sortBy = "balance" },
                    label = { Text("Balance Owed", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { if (sortBy == "balance") Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                )
            }

            if (sortedContacts.isEmpty()) {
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
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "No Ledger Found",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Adjust your search parameters, create a new customer ledger profile manually, or scan on the spot.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { showCreatePartyDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Ledger", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onNavigateToPhotoScan("") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Bill", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(sortedContacts, key = { it.name }) { summary ->
                        // Match real profile properties
                        val partyProfile = allParties.firstOrNull { it.name.trim().equals(summary.name, ignoreCase = true) }

                        ContactItemCard(
                            summary = summary,
                            onViewDetail = { onNavigateToPerson(summary.name) },
                            onCallClick = {
                                if (summary.mobile.isNotBlank()) {
                                    try {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${summary.mobile}"))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Cannot dial: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onAddEntry = {
                                onNavigateToSmartEntry(summary.name)
                            },
                            onScanBill = {
                                onNavigateToPhotoScan(summary.name)
                            },
                            onEditPartyProfile = {
                                if (partyProfile != null) {
                                    editingPartyProfile = partyProfile
                                } else {
                                    // Create a temporary layout model if transaction was logged on-the-fly
                                    editingPartyProfile = PartyEntity(
                                        id = UUID.randomUUID().toString(),
                                        name = summary.name,
                                        mobileNumber = summary.mobile,
                                        address = "",
                                        notes = "Automatically saved custom profile",
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                }
                            },
                            onDeletePartyProfile = {
                                if (partyProfile != null) {
                                    partyToDelete = partyProfile
                                } else {
                                    Toast.makeText(context, "Only explicit Ledger Contact profiles can be deleted.", Toast.LENGTH_SHORT).show()
                                }
                            }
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

    // --- Edit Party Dialog ---
    if (editingPartyProfile != null) {
        val targetParty = editingPartyProfile!!
        var editName by remember { mutableStateOf(targetParty.name) }
        var editMobile by remember { mutableStateOf(targetParty.mobileNumber) }
        var editAddress by remember { mutableStateOf(targetParty.address) }
        var editNotes by remember { mutableStateOf(targetParty.notes) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingPartyProfile = null },
            title = { Text("Edit Party Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (errorMsg != null) {
                        Text(errorMsg!!, color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it; errorMsg = null },
                        label = { Text("Party Name *") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editMobile,
                        onValueChange = { editMobile = it },
                        label = { Text("Mobile Number") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text("Address") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Personal Notes") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editName.trim().isBlank()) {
                            errorMsg = "Party Name is required."
                            return@TextButton
                        }
                        
                        // Check if it's dynamic or real DB profile
                        val matchDBProfile = allParties.any { it.id == targetParty.id }
                        if (matchDBProfile) {
                            viewModel.updateParty(
                                id = targetParty.id,
                                name = editName.trim(),
                                mobile = editMobile.trim(),
                                address = editAddress.trim(),
                                notes = editNotes.trim()
                            )
                        } else {
                            // If profile wasn't explicitly saved yet, insert it fully!
                            viewModel.createParty(
                                name = editName.trim(),
                                mobile = editMobile.trim(),
                                address = editAddress.trim(),
                                notes = editNotes.trim()
                            )
                        }
                        editingPartyProfile = null
                        Toast.makeText(context, "Party Ledger Profile Updated!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPartyProfile = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // --- Delete Confirmation Dialog ---
    if (partyToDelete != null) {
        val targetParty = partyToDelete!!
        AlertDialog(
            onDismissRequest = { partyToDelete = null },
            title = { Text("Delete Party Ledger Profile?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to permanently delete the profile of '${targetParty.name}'? All transactional records and ledger items associated with this person remain, but their contact details will be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteParty(targetParty)
                        partyToDelete = null
                        Toast.makeText(context, "Contact details deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { partyToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ContactItemCard(
    summary: ContactSummary,
    onViewDetail: () -> Unit,
    onCallClick: () -> Unit,
    onAddEntry: () -> Unit,
    onScanBill: () -> Unit,
    onEditPartyProfile: () -> Unit,
    onDeletePartyProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val netAbs = Math.abs(summary.netBalance)

    // Calculate dynamic status badge: Paid (Green), Pending (Orange), Overdue (Red), New (Blue)
    val (statusLabel, statusColor, statusBg) = if (summary.transactionCount == 0) {
        Triple("NEW", Color(0xFF1565C0), Color(0xFFE3F2FD))
    } else if (summary.netBalance == 0.0) {
        Triple("PAID", Color(0xFF2E7D32), Color(0xFFE8F5E9))
    } else if (summary.netBalance > 0.0 && (System.currentTimeMillis() - summary.lastTransactionTime) > (30L * 24L * 60L * 60L * 1000L)) {
        Triple("OVERDUE", Color(0xFFC62828), Color(0xFFFFEBEE))
    } else {
        Triple("PENDING", Color(0xFFEF6C00), Color(0xFFFFF3E0))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetail)
            .testTag("contact_item_card_${summary.name}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Row 1: Profile Initial Circle, Name, Status Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Initial Letter Bubble
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = summary.name.take(1).uppercase(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp, // Enlarged and prominent
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (summary.mobile.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = summary.mobile, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Color Status Badge
                Box(
                    modifier = Modifier
                        .background(statusBg, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Outstanding balance section
            Text(
                text = "Outstanding Balance".uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                letterSpacing = 0.5.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatCurrency(netAbs, if (summary.netBalance >= 0.0) "credit" else "debit", showSign = false),
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = when {
                        summary.netBalance > 0.0 -> CreditGreen
                        summary.netBalance < 0.0 -> DebitRed
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )

                if (summary.netBalance != 0.0) {
                    val iconArrow = if (summary.netBalance > 0.0) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward
                    val iconColor = if (summary.netBalance > 0.0) CreditGreen else DebitRed
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(iconColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = iconArrow, contentDescription = null, tint = iconColor, modifier = Modifier.size(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Last active Transaction Date
            val formattedDate = if (summary.lastTransactionTime > 0) {
                "Last active: ${Formatters.formatDate(summary.lastTransactionTime)}"
            } else {
                "No activity"
            }
            Text(
                text = formattedDate,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Total In Credit and Total Out Debit side-by-side display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TOTAL CREDIT (IN)", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = Formatters.formatCurrency(summary.totalIn, "credit", showSign = false),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = CreditGreen
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("TOTAL DEBIT (OUT)", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = Formatters.formatCurrency(summary.totalOut, "debit", showSign = false),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = DebitRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(8.dp))

            // Quick Actions Horizontal bar: View, Add Entry, Scan Bill, Edit Profile, Delete Profile
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Leftmost main action View Ledger
                TextButton(
                    onClick = onViewDetail,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("View Ledger", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                }

                // Grid actions row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Action 1: Add manual ledger entry
                    IconButton(
                        onClick = onAddEntry,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PostAdd,
                            contentDescription = "Add Entry",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Action 2: Scan bill directly prefills customer name
                    IconButton(
                        onClick = onScanBill,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Scan Bill",
                            tint = Color(0xFFE040FB),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Action 3: Edit Ledger Profile
                    IconButton(
                        onClick = onEditPartyProfile,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Action 4: Delete Ledger Profile (red)
                    IconButton(
                        onClick = onDeletePartyProfile,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Profile",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
