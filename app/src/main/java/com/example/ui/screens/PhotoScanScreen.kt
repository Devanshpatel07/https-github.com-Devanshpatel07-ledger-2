package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.db.TransactionEntity
import com.example.parser.GeminiBillingScanner
import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.translate
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class ScannedBillQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val isPdf: Boolean,
    var status: String = "Queued", // "Queued", "Scanning", "Scanned", "Failed", "Saved"
    var extractedData: ParsedEntry? = null,
    var errorMessage: String? = null
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PhotoScanScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allTransactions by viewModel.allTransactions.collectAsState()
    val allParties by viewModel.allParties.collectAsState()

    var scanQueue = remember { mutableStateListOf<ScannedBillQueueItem>() }
    var activeSelectItem by remember { mutableStateOf<ScannedBillQueueItem?>(null) }
    var latestCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Forms Editable States
    var editParty by remember { mutableStateOf(viewModel.parsedEntry.value?.party ?: "") }
    var editAmount by remember { mutableStateOf("") }
    var editBillDate by remember { mutableStateOf("") }
    var editInvoiceNumber by remember { mutableStateOf("") }
    var editCustomerName by remember { mutableStateOf(viewModel.parsedEntry.value?.party ?: "") }
    var editMobileNumber by remember { mutableStateOf("") }
    var editProductDetails by remember { mutableStateOf("") }
    var editQuantity by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var editGstTax by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf(TransactionType.DEBIT) }
    var editCategory by remember { mutableStateOf(TransactionCategory.OTHER) }

    // Sync form values on changing active selected item
    LaunchedEffect(activeSelectItem) {
        val data = activeSelectItem?.extractedData
        if (data != null) {
            editParty = data.party ?: ""
            editAmount = data.amount?.toString() ?: ""
            editBillDate = data.billDate ?: ""
            editInvoiceNumber = data.invoiceNumber ?: ""
            editCustomerName = data.customerName ?: ""
            editMobileNumber = data.mobileNumber ?: ""
            editProductDetails = data.productDetails ?: ""
            editQuantity = data.quantity ?: ""
            editPrice = data.price ?: ""
            editGstTax = data.gstTax ?: ""
            editType = data.type
            editCategory = data.category
        } else {
            editParty = ""
            editAmount = ""
            editBillDate = ""
            editInvoiceNumber = ""
            editCustomerName = ""
            editMobileNumber = ""
            editProductDetails = ""
            editQuantity = ""
            editPrice = ""
            editGstTax = ""
            editType = TransactionType.DEBIT
            editCategory = TransactionCategory.OTHER
        }
    }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                latestCameraUri?.let { uri ->
                    val name = "Camera_${System.currentTimeMillis()}.jpg"
                    val item = ScannedBillQueueItem(uri = uri, name = name, isPdf = false)
                    scanQueue.add(item)
                    if (activeSelectItem == null) {
                        activeSelectItem = item
                    }
                }
            }
        }
    )

    // Gallery Picker launcher (for multiple contents = bulk scan!)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
        onResult = { uris ->
            uris.forEach { uri ->
                val name = "Gallery_${System.currentTimeMillis() % 100000}.jpg"
                val item = ScannedBillQueueItem(uri = uri, name = name, isPdf = false)
                scanQueue.add(item)
                if (activeSelectItem == null) {
                    activeSelectItem = item
                }
            }
        }
    )

    // PDF Document Picker launcher (for multiple PDFs)
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            uris.forEach { uri ->
                val name = uri.lastPathSegment ?: "Document_${System.currentTimeMillis() % 100000}.pdf"
                val item = ScannedBillQueueItem(uri = uri, name = name, isPdf = true)
                scanQueue.add(item)
                if (activeSelectItem == null) {
                    activeSelectItem = item
                }
            }
        }
    )

    fun startBulkAiScanning() {
        scope.launch {
            for (i in scanQueue.indices) {
                val item = scanQueue[i]
                if (item.status == "Queued" || item.status == "Failed") {
                    scanQueue[i] = item.copy(status = "Scanning")
                    if (activeSelectItem?.id == item.id) {
                        activeSelectItem = scanQueue[i]
                    }

                    try {
                        val parsed = GeminiBillingScanner.scanBillImage(context, item.uri)
                        if (parsed != null) {
                            val scannedItem = item.copy(
                                status = "Scanned",
                                extractedData = parsed
                            )
                            scanQueue[i] = scannedItem
                            if (activeSelectItem?.id == item.id) {
                                activeSelectItem = scannedItem
                            }
                        } else {
                            val failedItem = item.copy(status = "Failed", errorMessage = "Could not parse structure.")
                            scanQueue[i] = failedItem
                            if (activeSelectItem?.id == item.id) {
                                activeSelectItem = failedItem
                            }
                        }
                    } catch (e: Exception) {
                        val failedItem = item.copy(status = "Failed", errorMessage = e.message)
                        scanQueue[i] = failedItem
                        if (activeSelectItem?.id == item.id) {
                            activeSelectItem = failedItem
                        }
                        Log.e("BulkScan", "Failed compiling AI response", e)
                    }
                }
            }
        }
    }

    // Check duplicate existence
    val isDuplicate = remember(editInvoiceNumber, editAmount, editParty, allTransactions) {
        val amt = editAmount.toDoubleOrNull() ?: 0.0
        val invoice = editInvoiceNumber.trim()
        val party = editParty.trim()
        if (amt == 0.0) false
        else {
            allTransactions.any { tx ->
                tx.amount == amt && (
                    (invoice.isNotBlank() && tx.notes.contains(invoice, ignoreCase = true)) ||
                    (party.isNotBlank() && tx.party?.contains(party, ignoreCase = true) == true)
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(translate("scan_bill_title"), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_photoscan_button")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Interactive File Selection Area
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = translate("scan_prompt"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        // 3 Primary Action Buttons Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Camera Capture Icon Button Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        val tempFile = File.createTempFile("photo_scan_", ".jpg", context.cacheDir)
                                        val uri = FileProvider.getUriForFile(context, "com.example.fileprovider", tempFile)
                                        latestCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    }
                                    .testTag("btn_camera_capture"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Capture Native Camera",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Camera", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }

                            // Gallery Upload Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { galleryLauncher.launch("image/*") }
                                    .testTag("btn_gallery_upload"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "Upload gallery photo",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Gallery", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }

                            // PDF Upload Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { pdfPickerLauncher.launch(arrayOf("application/pdf")) }
                                    .testTag("btn_pdf_upload"),
                                colors = CardDefaults.cardColors(containerColor = CardDefaults.cardColors().containerColor),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "Upload local PDF bill",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("PDF Invoice", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            // Bulk scan queue status row
            if (scanQueue.isNotEmpty()) {
                item {
                    Text(
                        text = "BULK SCANNING QUEUE (${scanQueue.size} FILES)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(scanQueue) { _, item ->
                            val isSelected = activeSelectItem?.id == item.id
                            Card(
                                modifier = Modifier
                                    .width(130.dp)
                                    .clickable { activeSelectItem = item }
                                    .testTag("queue_item_${item.id}"),
                                border = BorderStroke(2.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Icon indicator depending on PDF vs JPG
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (item.isPdf) Color(0xFFFFEBEE) else Color(0xFFE3F2FD)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (item.isPdf) Icons.Default.Description else Icons.Default.Image,
                                            contentDescription = null,
                                            tint = if (item.isPdf) Color(0xFFDC2626) else MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = item.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Display precise status message
                                    val (statusLabel, statusColor) = when (item.status) {
                                        "Scanning" -> Pair("Scanning...", Color(0xFFF59E0B))
                                        "Scanned" -> Pair("Extracted", CreditGreen)
                                        "Saved" -> Pair("Saved ✓", Color.Gray)
                                        "Failed" -> Pair("Failed ✗", DebitRed)
                                        else -> Pair("Queued", Color.Gray)
                                    }

                                    Text(
                                        text = statusLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Global Bulk Scan Trigger
                    Button(
                        onClick = { startBulkAiScanning() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_trigger_bulk_ai_scan")
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(translate("btn_scan"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Editable parsed detail review before safe saving
            if (activeSelectItem != null) {
                val item = activeSelectItem!!
                item {
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = translate("extracted_title"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // If scanning is active
                    if (item.status == "Scanning") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = translate("scanning"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (item.status == "Failed") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = DebitRed)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(translate("scan_failed"), fontWeight = FontWeight.Bold, color = DebitRed)
                                }
                                Text(
                                    text = item.errorMessage ?: "Unknown Error",
                                    fontSize = 12.sp,
                                    color = DebitRed,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    } else if (item.status == "Queued") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "This item is waiting to be scanned. Tap 'Scan Receipt with AI' to process with Gemini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Extracted Scanned Forms Panel
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Type Selector Row debit/credit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editType = TransactionType.DEBIT },
                                    border = BorderStroke(
                                        2.dp,
                                        if (editType == TransactionType.DEBIT) DebitRed else Color.Transparent
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = if (editType == TransactionType.DEBIT) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                        Text("DEBIT (Payment Made)", fontWeight = FontWeight.Bold, color = if (editType == TransactionType.DEBIT) DebitRed else Color.Gray, fontSize = 12.sp)
                                    }
                                }

                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editType = TransactionType.CREDIT },
                                    border = BorderStroke(
                                        2.dp,
                                        if (editType == TransactionType.CREDIT) CreditGreen else Color.Transparent
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = if (editType == TransactionType.CREDIT) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                        Text("CREDIT (Income Received)", fontWeight = FontWeight.Bold, color = if (editType == TransactionType.CREDIT) CreditGreen else Color.Gray, fontSize = 12.sp)
                                    }
                                }
                            }

                            // Duplicate Warning Banner
                            if (isDuplicate) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD)),
                                    border = BorderStroke(1.dp, Color(0xFFFFEBAA))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "⚠️ Duplicate Warning: A transaction with this Invoice Number, Date, or Amount already exists in this customer's ledger.",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309)
                                        )
                                    }
                                }
                            }

                            // Core Fields
                            OutlinedTextField(
                                value = editParty,
                                onValueChange = { editParty = it },
                                label = { Text("Shop / Customer/Contract Name *") },
                                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("field_party_name"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = editAmount,
                                onValueChange = { editAmount = it },
                                label = { Text("Total Net Amount *") },
                                leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("field_amount"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = editBillDate,
                                    onValueChange = { editBillDate = it },
                                    label = { Text("Bill/Invoice Date") },
                                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_bill_date"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                OutlinedTextField(
                                    value = editInvoiceNumber,
                                    onValueChange = { editInvoiceNumber = it },
                                    label = { Text("Invoice Number") },
                                    leadingIcon = { Icon(Icons.Default.Receipt, contentDescription = null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_invoice_number"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = editCustomerName,
                                    onValueChange = { editCustomerName = it },
                                    label = { Text("Customer/Buyer Name") },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_customer_name"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                OutlinedTextField(
                                    value = editMobileNumber,
                                    onValueChange = { editMobileNumber = it },
                                    label = { Text("Contact Number") },
                                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_contact_number"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            OutlinedTextField(
                                value = editProductDetails,
                                onValueChange = { editProductDetails = it },
                                label = { Text("Product Details / Items text") },
                                leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("field_product_details"),
                                shape = RoundedCornerShape(12.dp),
                                maxLines = 4
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = editQuantity,
                                    onValueChange = { editQuantity = it },
                                    label = { Text("Qty / Weight") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_quantity"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                OutlinedTextField(
                                    value = editPrice,
                                    onValueChange = { editPrice = it },
                                    label = { Text("Prices list") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_price_list"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                OutlinedTextField(
                                    value = editGstTax,
                                    onValueChange = { editGstTax = it },
                                    label = { Text("Tax / GST") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("field_tax_gst"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            // Category Selector Chips with flow row
                            Text(
                                text = translate("dialog_cat_title"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TransactionCategory.values().forEach { category ->
                                    val isCatSelected = editCategory == category
                                    FilterChip(
                                        selected = isCatSelected,
                                        onClick = { editCategory = category },
                                        label = { Text("${category.emoji} ${category.displayName}", fontSize = 11.sp) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // One-Click Save Button
                            Button(
                                onClick = {
                                    val amtDouble = editAmount.toDoubleOrNull()
                                    if (editParty.trim().isBlank() || amtDouble == null) {
                                        return@Button
                                    }

                                    // Auto Counterparty profile building
                                    val trimName = editParty.trim()
                                    val existParty = allParties.any { it.name.trim().equals(trimName, ignoreCase = true) }
                                    if (!existParty && trimName.isNotBlank()) {
                                        viewModel.createParty(
                                            name = trimName,
                                            mobile = editMobileNumber.trim(),
                                            address = "",
                                            notes = "Auto profile created from invoice scan matching buyer ${editCustomerName.trim()}"
                                        )
                                    }

                                    // Build precise composite notes log
                                    val compositeNotes = buildString {
                                        append("AI Invoice Scan")
                                        if (editInvoiceNumber.isNotBlank()) append("\nInvoice No: $editInvoiceNumber")
                                        if (editCustomerName.isNotBlank()) append("\nCustomer: $editCustomerName")
                                        if (editProductDetails.isNotBlank()) append("\nProducts: $editProductDetails")
                                        if (editQuantity.isNotBlank()) append("\nQuantity: $editQuantity")
                                        if (editPrice.isNotBlank()) append("\nPrices: $editPrice")
                                        if (editGstTax.isNotBlank()) append("\nGST/Tax: $editGstTax")
                                        if (editBillDate.isNotBlank()) append("\nBill Date: $editBillDate")
                                    }

                                    val finalTransaction = TransactionEntity(
                                        id = UUID.randomUUID().toString(),
                                        timestamp = System.currentTimeMillis(),
                                        amount = amtDouble,
                                        type = editType.value,
                                        category = editCategory.value,
                                        party = trimName,
                                        notes = compositeNotes,
                                        photoPath = item.extractedData?.localPhotoPath, // Safe linked permanent internal photo file path!
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis()
                                    )

                                    viewModel.insertTransaction(finalTransaction)

                                    // Mark item as saved
                                    val index = scanQueue.indexOfFirst { it.id == item.id }
                                    if (index != -1) {
                                        scanQueue[index] = item.copy(status = "Saved")
                                    }

                                    // Automatically load next scanned item if available, otherwise clear
                                    val nextPending = scanQueue.firstOrNull { it.status == "Scanned" }
                                    activeSelectItem = nextPending
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CreditGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("btn_save_scanned_record"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(translate("save_record"), fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }
}
