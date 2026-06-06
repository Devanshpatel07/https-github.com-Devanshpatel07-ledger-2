package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import java.io.File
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
import com.example.types.TransactionCategory
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.NavBg
import com.example.ui.theme.Purple40
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transactionId: String,
    viewModel: TransactionViewModel,
    onNavigateToEdit: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allTransactions by viewModel.allTransactions.collectAsState()
    val transaction = allTransactions.find { it.id == transactionId }

    var showDeleteConfirmation by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "Transaction details", 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ) 
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_to_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Go Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        if (transaction == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Transaction record not found",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
            }
            return@Scaffold
        }

        val category = TransactionCategory.fromValue(transaction.category)
        val isCredit = transaction.type.lowercase() == "credit"
        val activeColor = if (isCredit) CreditGreen else DebitRed

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Scrollable Content
            DetailScrollableContent(
                transaction = transaction,
                category = category,
                isCredit = isCredit,
                activeColor = activeColor,
                modifier = Modifier.fillMaxSize()
            )

            // Edit / Delete Action Buttons anchored Float at bottom
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Outlined Delete Button (Red)
                OutlinedButton(
                    onClick = { showDeleteConfirmation = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DebitRed),
                    border = BorderStroke(1.dp, DebitRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(56.dp)
                        .testTag("delete_transaction_button")
                ) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                // Solid Edit/Modify Button (Purple)
                Button(
                    onClick = {
                        viewModel.loadTransactionForEditing(transaction)
                        onNavigateToEdit()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(2.5f)
                        .height(56.dp)
                        .testTag("edit_transaction_button")
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Record", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    // --- Confirmation Dialog ---
    if (showDeleteConfirmation) {
        val entry = transaction ?: return
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This will permanently remove this record from your local device storage. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(entry)
                        showDeleteConfirmation = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = DebitRed),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Confirm Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DetailScrollableContent(
    transaction: com.example.db.TransactionEntity,
    category: TransactionCategory,
    isCredit: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    val notes = transaction.notes

    // Preloaded fields from Scan invoices
    val invoiceNumber = parseNotesField(notes, "Invoice No")
    val customerName = parseNotesField(notes, "Customer") ?: transaction.party
    val productDetails = parseNotesField(notes, "Products")
    val quantity = parseNotesField(notes, "Quantity")
    val unitPrice = parseNotesField(notes, "Prices")
    val gstTax = parseNotesField(notes, "GST/Tax")
    val billDate = parseNotesField(notes, "Bill Date")

    val reason = parseNotesField(notes, "Reason") ?: if (notes.contains("Invoice Scan", true)) "Business Invoice Scan" else "General Ledger Entry"
    val paymentMethod = parseNotesField(notes, "Payment Method") ?: parseNotesField(notes, "Payment") ?: detectPaymentMethod(notes)

    // filter other values to find standard raw notes summary
    val filteredRemarks = remember(notes) {
        val keys = listOf("Invoice No", "Customer", "Products", "Quantity", "Prices", "GST/Tax", "Bill Date", "Reason", "Payment Method", "Payment")
        val lines = notes.lines().filter { line ->
            val hasPrefix = keys.any { key -> line.split(":", limit = 2).firstOrNull()?.trim()?.equals(key, ignoreCase = true) == true }
            !hasPrefix && !line.trim().equals("AI Invoice Scan", ignoreCase = true)
        }.joinToString("\n").trim()
        
        if (lines.isEmpty()) "No additional remarks listed." else lines
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Hero Card containing detailed amount info
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Category emoji icon circle using AvatarBg
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AvatarBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = category.emoji, fontSize = 32.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Big styled currency balance
                Text(
                    text = Formatters.formatCurrency(transaction.amount, transaction.type, showSign = true),
                    color = activeColor,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Small debit / credit badge
                Box(
                    modifier = Modifier
                        .background(activeColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isCredit) "CREDIT (INFLOW)" else "DEBIT (OUTFLOW)",
                        color = activeColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // Section header
        Text(
            text = "TRANSACTION INFORMATION",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        // General Category and Date-Time Rows
        InfoRowItem(
            label = "Category",
            value = category.displayName,
            icon = Icons.Default.Category
        )

        val fullTimeDate = "${Formatters.formatDate(transaction.timestamp)} at ${Formatters.formatTime(transaction.timestamp)}"
        InfoRowItem(
            label = "Date & Time",
            value = fullTimeDate,
            icon = Icons.Default.CalendarMonth
        )

        // Party Row with user emoji avatar
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (customerName ?: "G").take(1).uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "CUSTOMER / PARTY NAME",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = customerName ?: "General Cash / Self",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Display OCR Scanned dynamic fields block
        if (invoiceNumber != null || productDetails != null || quantity != null || unitPrice != null || gstTax != null || billDate != null) {
            Text(
                text = "SCANNED INVOICE EXTRACTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
            )

            if (invoiceNumber != null) {
                InfoRowItem(label = "Invoice Number", value = invoiceNumber, icon = Icons.Default.Receipt)
            }
            if (billDate != null) {
                InfoRowItem(label = "Invoice Bill Date", value = billDate, icon = Icons.Default.CalendarToday)
            }
            if (productDetails != null) {
                InfoRowItem(label = "Product/Service Details", value = productDetails, icon = Icons.Default.ShoppingCart)
            }
            if (quantity != null) {
                InfoRowItem(label = "Quantity", value = quantity, icon = Icons.Default.FormatListNumbered)
            }
            if (unitPrice != null) {
                val amtPriceVal = unitPrice.toDoubleOrNull()
                val priceLabel = if (amtPriceVal != null) Formatters.formatCurrency(amtPriceVal) else unitPrice
                InfoRowItem(label = "Unit Price", value = priceLabel, icon = Icons.Default.Sell)
            }
            if (gstTax != null) {
                InfoRowItem(label = "GST / Taxes Info", value = gstTax, icon = Icons.Default.Percent)
            }
        }

        // Display standard context attributes
        Text(
            text = "TRANSACTION CONTEXT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
        )

        InfoRowItem(label = "Reason for Transaction", value = reason, icon = Icons.Default.HelpOutline)
        InfoRowItem(label = "Payment Method", value = paymentMethod, icon = Icons.Default.Payment)

        // Metadata references
        Text(
            text = "SYSTEM METADATA",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
        )
        InfoRowItem(label = "Created By", value = transaction.createdBy ?: "Guest User", icon = Icons.Default.Create)
        val lastUpdateStr = Formatters.formatDate(transaction.updatedAt) + " at " + Formatters.formatTime(transaction.updatedAt)
        InfoRowItem(label = "Last Updated Date", value = lastUpdateStr, icon = Icons.Default.Update)
        InfoRowItem(label = "Transaction ID", value = transaction.id, icon = Icons.Default.Fingerprint)

        // Expandable card for Full Description / Custom notes
        Text(
            text = "NOTES & REMARKS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
        )

        ExpandableNotesCard(
            label = "Transaction Full Description / Details",
            value = notes,
            icon = Icons.Default.Description
        )

        // original scanned file image attachments
        if (!transaction.photoPath.isNullOrBlank()) {
            Text(
                text = "ATTACHED SCAN DOCUMENT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
            )
            val attachmentFile = remember(transaction.photoPath) { File(transaction.photoPath) }
            if (attachmentFile.exists()) {
                val bitmap = remember(transaction.photoPath) {
                    try {
                        BitmapFactory.decodeFile(transaction.photoPath)
                    } catch (e: Exception) {
                        null
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Original Scanned Bill Attachment",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = activeColor, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("PDF Bill Attachment Loaded", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(100.dp)) // Floating buffer at bottom of scroll container to offset floating action buttons
    }
}

@Composable
fun InfoRowItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ExpandableNotesCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val isLongText = value.length > 150 || value.lines().size > 4
    val displayText = if (!isLongText || expanded) value else value.lines().take(3).joinToString("\n") + "..."

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = label.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = displayText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )
            if (isLongText) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { expanded = !expanded },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (expanded) "Read Less" else "Read More",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

// Helper methods inside the file for parsing notes fields dynamically
private fun parseNotesField(notes: String, key: String): String? {
    for (line in notes.lines()) {
        val parts = line.split(":", limit = 2)
        if (parts.size == 2 && parts[0].trim().equals(key, ignoreCase = true)) {
            return parts[1].trim()
        }
    }
    return null
}

private fun detectPaymentMethod(notes: String): String {
    val lower = notes.lowercase()
    return when {
        lower.contains("upi") || lower.contains("gpay") || lower.contains("phonepe") || lower.contains("paytm") -> "UPI Transfer"
        lower.contains("bank") || lower.contains("neft") || lower.contains("rtgs") || lower.contains("transfer") -> "Bank Transfer"
        lower.contains("cash") -> "Cash Payment"
        lower.contains("card") || lower.contains("credit card") || lower.contains("debit card") -> "Card Payment"
        else -> "Cash/UPI/Bank (General)"
    }
}
