package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.TransactionEntity
import com.example.types.TransactionCategory
import com.example.ui.components.TransactionRow
import com.example.ui.theme.AppTextDark
import com.example.ui.theme.BorderColor
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.NavBg
import com.example.ui.theme.Purple40
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    viewModel: TransactionViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val filterCategory by viewModel.filterCategory.collectAsState()
    val dateFilterMode by viewModel.dateFilterMode.collectAsState()
    val startDateFilter by viewModel.startDateFilter.collectAsState()
    val endDateFilter by viewModel.endDateFilter.collectAsState()
    
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()
    val showUndo by viewModel.showUndoPrompt.collectAsState()
    val selectedTransactionId by viewModel.selectedTransactionId.collectAsState()
    val editingTransactionId by viewModel.editingTransactionId.collectAsState()

    var showCustomDateDialog by remember { mutableStateOf(false) }

    // Grouping sorted transactions list by formatted date
    val groupedTransactions = filteredTransactions.groupBy { Formatters.formatDate(it.timestamp) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Transactions Ledger",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppTextDark
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go Back",
                            tint = AppTextDark
                        )
                    }
                },
                actions = {
                    // Export CSV Top Right Action!
                    IconButton(
                        onClick = { viewModel.exportToCSV(context) },
                        modifier = Modifier.testTag("share_statement_csv")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share CSV Ledger Statement",
                            tint = Purple40
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                
                // 1. Sleek Search Bar with soft ItemBg background
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = "Search notes or party name...",
                            fontSize = 14.sp,
                            color = AppTextDark.copy(alpha = 0.6f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = AppTextDark.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear Search",
                                    tint = AppTextDark.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ItemBg,
                        unfocusedContainerColor = ItemBg,
                        focusedBorderColor = Purple40,
                        unfocusedBorderColor = BorderColor,
                        focusedTextColor = AppTextDark,
                        unfocusedTextColor = AppTextDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("search_text_input")
                )

                // 2. Type Filter Tabs (All | Expenses | Income)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val types = listOf("All", "Expenses", "Income")
                    types.forEach { type ->
                        val isSelected = filterType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Purple40 else NavBg)
                                .clickable { viewModel.updateFilterType(type) }
                                .testTag("filter_tab_$type"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.White else Color(0xFF49454F)
                            )
                        }
                    }
                }

                // 3. Date Filter Tabs (All | Daily | Weekly | Monthly | Custom Date Range)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dateModes = listOf("All", "Daily", "Weekly", "Monthly", "Custom")
                    items(dateModes) { mode ->
                        val isSelected = dateFilterMode == mode
                        val label = when (mode) {
                            "All" -> "All Dates"
                            "Daily" -> "Today"
                            "Weekly" -> "Past 7 Days"
                            "Monthly" -> "Past Month"
                            else -> "Custom Range"
                        }
                        Row(
                            modifier = Modifier
                                .background(
                                    if (isSelected) Purple40 else NavBg,
                                    RoundedCornerShape(10.dp)
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (mode == "Custom") {
                                        showCustomDateDialog = true
                                    } else {
                                        viewModel.updateDateFilterMode(mode)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("date_mode_$mode"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (isSelected) Color.White else Color.Gray
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else Color(0xFF49454F)
                            )
                        }
                    }
                }

                // Show active custom limits if defined
                if (dateFilterMode == "Custom" && startDateFilter != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filtered: ${Formatters.formatDate(startDateFilter!!)} to ${Formatters.formatDate(endDateFilter ?: System.currentTimeMillis())}",
                            fontSize = 11.sp,
                            color = Purple40,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "[Clear]",
                            fontSize = 11.sp,
                            color = Color.Red,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                viewModel.updateDateFilterMode("All")
                                viewModel.updateDateRange(null, null)
                            }
                        )
                    }
                }

                // 4. Category Horizontal Pill List
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp, top = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isAllSelected = filterCategory == null
                        CategoryPill(
                            label = "All Spends",
                            emoji = "💼",
                            isSelected = isAllSelected,
                            onClick = { viewModel.updateFilterCategory(null) }
                        )
                    }
                    items(TransactionCategory.values()) { cat ->
                        val isSelected = filterCategory == cat.value
                        CategoryPill(
                            label = cat.displayName,
                            emoji = cat.emoji,
                            isSelected = isSelected,
                            onClick = { viewModel.updateFilterCategory(cat.value) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 5. Ledger Grouped Dates List with swipe-to-dismiss deletion
                if (groupedTransactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = AppTextDark.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No matched transactions found",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = AppTextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Adjust your search query or filters above.",
                                fontSize = 13.sp,
                                color = AppTextDark.copy(alpha = 0.7f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        groupedTransactions.forEach { (dateGroup, txList) ->
                            item {
                                Text(
                                    text = dateGroup.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Purple40,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 8.dp)
                                )
                            }

                            items(txList, key = { it.id }) { tx ->
                                val isHighlighted = tx.id == selectedTransactionId || tx.id == editingTransactionId
                                SwipeDismissibleRow(
                                    transaction = tx,
                                    onDelete = { viewModel.deleteTransaction(tx) },
                                    onClick = {
                                        viewModel.selectTransaction(tx.id)
                                        onNavigateToDetail(tx.id)
                                    },
                                    isHighlighted = isHighlighted
                                )
                            }
                        }
                        
                        item {
                            Spacer(modifier = Modifier.height(84.dp))
                        }
                    }
                }
            }

            // 6. UNDO Banner Toast Prompt overlay
            AnimatedVisibility(
                visible = showUndo,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Transaction deleted",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        TextButton(
                            onClick = { viewModel.undoDelete() },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF10B981)),
                            modifier = Modifier.testTag("undo_delete_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("UNDO", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Date Range Picker Simulation Dialog
    if (showCustomDateDialog) {
        var daysBackStart by remember { mutableStateOf("0") }
        var daysBackEnd by remember { mutableStateOf("0") }

        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            title = { Text("Filter Date Range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Set relative dates by typing days offset back from today (e.g. 5 days ago to 2 days ago):",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    OutlinedTextField(
                        value = daysBackStart,
                        onValueChange = { daysBackStart = it },
                        label = { Text("Start Days Ago") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysBackEnd,
                        onValueChange = { daysBackEnd = it },
                        label = { Text("End Days Ago") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val sBack = daysBackStart.toLongOrNull() ?: 0L
                    val eBack = daysBackEnd.toLongOrNull() ?: 0L
                    
                    val now = System.currentTimeMillis()
                    // Start date is further in the past (more days back)
                    val sTime = now - (sBack * 24 * 60 * 60 * 1000L)
                    // End date is closer to now (fewer days back)
                    val eTime = now - (eBack * 24 * 60 * 60 * 1000L)

                    viewModel.updateDateFilterMode("Custom")
                    viewModel.updateDateRange(
                        start = minOf(sTime, eTime),
                        end = maxOf(sTime, eTime)
                    )
                    showCustomDateDialog = false
                }, modifier = Modifier.testTag("apply_custom_date")) {
                    Text("Apply Range")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeDismissibleRow(
    transaction: TransactionEntity,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { // Swipe left
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val color = Color(0xFFEF4444)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DELETE",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Trash delete swap",
                        tint = Color.White
                    )
                }
            }
        },
        content = {
            TransactionRow(
                transaction = transaction,
                onClick = onClick,
                isHighlighted = isHighlighted,
                onDeleteClick = onDelete
            )
        },
        modifier = modifier
    )
}

@Composable
fun CategoryPill(
    label: String,
    emoji: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                if (isSelected) Color(0xFFEADDFF) else NavBg,
                RoundedCornerShape(12.dp)
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("category_pill_$label"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = emoji, fontSize = 13.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) DeepPurpleText else Color(0xFF49454F)
        )
    }
}
