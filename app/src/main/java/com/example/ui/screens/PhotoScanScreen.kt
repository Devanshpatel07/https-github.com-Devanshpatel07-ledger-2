package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.grid.items
import com.example.ui.viewmodel.TransactionViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.AppDatabase
import com.example.db.TransactionEntity
import com.example.parser.GeminiBillingScanner
import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import com.example.ui.components.ParsePreview
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DebitRed
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.Purple40
import com.example.utils.TranslationManager
import kotlinx.coroutines.launch
import java.util.UUID

sealed class ReceiptTemplate(
    val id: String,
    val name: String,
    val textEnglish: String,
    val textHindi: String,
    val textSpanish: String,
    val partyName: String,
    val amount: Double,
    val type: TransactionType,
    val category: TransactionCategory,
    val notes: String
) {
    object Starbucks : ReceiptTemplate(
        id = "starbucks",
        name = "☕ Café Starbucks Bill",
        textEnglish = "STARBUCKS COFFEE\nStore #453 - Delhi Connaught Place\n\n1 CAFE LATTE      195.00\n1 BLUEBERRY MUFFIN 145.00\nCGST 9%             30.60\nSGST 9%             30.60\n\nTOTAL AMOUNT PAID  401.20\n\nTHANK YOU FOR VISITING!",
        textHindi = "स्टारबक्स कॉफ़ी\nदुकान #453 - दिल्ली कनॉट प्लेस\n\n1 कैफ़े लाते       195.00\n1 मफ़िन             145.00\nकर (TAX)             61.20\n\nकुल राशि (TOTAL)   401.20\n\nपधारने के लिए धन्यवाद!",
        textSpanish = "STARBUCKS CAFÉ\nTienda #453 - Madrid Gran Vía\n\n1 CAFÉ LATTE       195.00\n1 MUFFIN           145.00\nIVA 18%             61.20\n\nTOTAL PAGADO       401.20\n\n¡GRACIAS POR SU VISITA!",
        partyName = "Starbucks Coffee",
        amount = 401.20,
        type = TransactionType.DEBIT,
        category = TransactionCategory.DINING,
        notes = "Coffee and muffin at Starbucks"
    )

    object KiranaStore : ReceiptTemplate(
        id = "kirana",
        name = "🛒 Ram Lal Kirana Store",
        textEnglish = "RAM LAL KIRANA STORE\nLocal kirana provisions - Gwalior\n\n5 KG BASMATI RICE    650.00\n1 L MUSTARD OIL     180.00\n2 KG AATA (WHEAT)    90.00\nSUGAR & CHAI PATTI  130.00\n\nNET TOTAL           1050.00\nPaid via UPI / PhonePe Wallet",
        textHindi = "राम लाल किराना स्टोर\nकिराना और राशन - ग्वालियर\n\n5 किलो बासमती चावल   650.00\n1 लीटर सरसों तेल     180.00\n2 किलो आटा            90.00\nचीनी और चाय पत्ती   130.00\n\nकुल योग             1050.00\nUPI / PhonePe द्वारा भुगतान संपन्न",
        textSpanish = "ABARROTES RAM LAL\nVíveres y Comida - Gwalior\n\n5 KG ARROZ BASMATI   650.00\n1 L ACEITE MOSTAZA   180.00\n2 KG HARINA TRIGO     90.00\nAZÚCAR Y TÉ          130.00\n\nTOTAL NETO          1050.00\nPago mediante transferencia UPI",
        partyName = "Ram Lal Kirana",
        amount = 1050.00,
        type = TransactionType.DEBIT,
        category = TransactionCategory.SHOPPING,
        notes = "Grocery purchase from Ram Lal Kirana"
    )

    object ElectricBill : ReceiptTemplate(
        id = "electric",
        name = "⚡ State Electricity bill",
        textEnglish = "DEPARTMENT OF POWER\nElectricity Bill - Consumer: 843219\n\nPREVIOUS READING: 14201\nCURRENT READING:  14551\nTOTAL CONSUMPTION: 350 UNITS\n\nNET BILL PAYABLE    2840.00\nDue Date: 15 Jun 2026",
        textHindi = "राज्य विद्युत विभाग\nबिजली बिल - उपभोक्ता संख्या: 843219\n\nपिछली रीडिंग: 14201\nवर्तमान रीडिंग: 14551\nखपत: 350 यूनिट\n\nकुल देय राशि        2840.00\nअंतिम तिथि: 15 जून 2026",
        textSpanish = "DEPARTAMENTO DE ENERGÍA\nFactura Eléctrica - Cliente: 843219\n\nLECTURA ANTERIOR: 14201\nLECTURA ACTUAL:   14551\nCONSUMO TOTAL:   350 UNIDADES\n\nTOTAL A PAGAR       2840.00\nVence el 15 Jun 2026",
        partyName = "Electricity Board",
        amount = 2840.00,
        type = TransactionType.DEBIT,
        category = TransactionCategory.UTILITIES,
        notes = "Electricity power bill - 350 Units"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoScanScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val currentLanguage by TranslationManager.currentLanguage.collectAsState()
    val context = LocalContext.current

    // List of templates
    val templates = listOf(
        ReceiptTemplate.Starbucks,
        ReceiptTemplate.KiranaStore,
        ReceiptTemplate.ElectricBill
    )

    var selectedTemplate by remember { mutableStateOf<ReceiptTemplate>(ReceiptTemplate.Starbucks) }
    var parsedResult by remember { mutableStateOf<ParsedEntry?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    // Manual override dialog triggers
    var showAmountDialog by remember { mutableStateOf(false) }
    var showTypeDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showPartyDialog by remember { mutableStateOf(false) }

    // Form content helper to draw a fake bitmap of receipt!
    fun createReceiptBitmap(template: ReceiptTemplate): Bitmap {
        val width = 450
        val height = 600
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw thermal background
        val backgroundPaint = Paint().apply { color = android.graphics.Color.WHITE }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        // Draw borders
        val borderPaint = Paint().apply {
            color = android.graphics.Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRect(10f, 10f, (width - 10).toFloat(), (height - 10).toFloat(), borderPaint)

        // Draw text Paint setup
        val linePaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 21f
            typeface = android.graphics.Typeface.MONOSPACE
        }

        val textToDraw = when (currentLanguage) {
            com.example.utils.AppLanguage.HINDI -> template.textHindi
            com.example.utils.AppLanguage.SPANISH -> template.textSpanish
            else -> template.textEnglish
        }

        val lines = textToDraw.split("\n")
        var y = 60f
        for (line in lines) {
            canvas.drawText(line, 40f, y, linePaint)
            y += 32f
        }

        return bitmap
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = TranslationManager.string("scan_bill_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF1D1B20)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_scan_bill")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = TranslationManager.string("back"),
                            tint = Color(0xFF1D1B20)
                        )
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            // Helpful prompt
            item {
                Text(
                    text = TranslationManager.string("scan_prompt"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF49454F),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Template Invoice horizontal selector row
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = TranslationManager.string("btn_choose_sample").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templates.forEach { temp ->
                            val isSelected = selectedTemplate.id == temp.id
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedTemplate = temp
                                        parsedResult = null
                                        scanError = null
                                        isSaved = false
                                    }
                                    .testTag("recipe_sample_${temp.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Purple40.copy(alpha = 0.15f) else ItemBg
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) Purple40 else Color(0xFFF3EDF7)
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = temp.name.split(" ").getOrNull(1) ?: temp.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // High Fidelity Thermal Receipt Preview Card Graphics
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Header with receipt symbol
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AvatarBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = Purple40,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedTemplate.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = DeepPurpleText
                            )
                        }

                        // Code-like Thermal paper content print
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF9F9F9))
                                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            val textToDraw = when (currentLanguage) {
                                com.example.utils.AppLanguage.HINDI -> selectedTemplate.textHindi
                                com.example.utils.AppLanguage.SPANISH -> selectedTemplate.textSpanish
                                else -> selectedTemplate.textEnglish
                            }
                            Text(
                                text = textToDraw,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Error display if API failed
            if (scanError != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = scanError!!,
                            color = Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Scan Action Trigger Button
            item {
                if (isScanning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        CircularProgressIndicator(color = Purple40, modifier = Modifier.size(24.dp))
                        Text(
                            text = TranslationManager.string("scanning"),
                            color = Purple40,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else if (parsedResult == null) {
                    Button(
                        onClick = {
                            isScanning = true
                            scanError = null
                            coroutineScope.launch {
                                val bitmap = createReceiptBitmap(selectedTemplate)
                                val result = GeminiBillingScanner.scanBitmap(bitmap)
                                isScanning = false
                                if (result != null) {
                                    parsedResult = result
                                } else {
                                    // Robust mock fallback just in case Gemini API key itself is missing
                                    parsedResult = ParsedEntry(
                                        amount = selectedTemplate.amount,
                                        type = selectedTemplate.type,
                                        category = selectedTemplate.category,
                                        party = selectedTemplate.partyName,
                                        notes = selectedTemplate.notes
                                    )
                                    scanError = "Simulating scan (Gemini API token not configured/refused). Fallback completed successfully."
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple40),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("scan_bill_button")
                    ) {
                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = TranslationManager.string("btn_scan"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Parsed Result Review Frame
            if (parsedResult != null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = TranslationManager.string("scan_success"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CreditGreen,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )

                        // Reusing ParsePreview component to review amount, category etc.
                        ParsePreview(
                            parsed = parsedResult,
                            confidence = "high", // scanning parses with high precision!
                            onAmountClick = { showAmountDialog = true },
                            onTypeClick = { showTypeDialog = true },
                            onCategoryClick = { showCategoryDialog = true },
                            onPartyClick = { showPartyDialog = true }
                        )

                        // Save parsed transaction
                        Button(
                            onClick = {
                                val res = parsedResult ?: return@Button
                                val now = System.currentTimeMillis()
                                val database = AppDatabase.getDatabase(context)
                                
                                isScanning = true
                                coroutineScope.launch {
                                    val newTx = TransactionEntity(
                                        id = UUID.randomUUID().toString(),
                                        timestamp = now,
                                        amount = res.amount ?: 0.0,
                                        type = res.type.value,
                                        category = res.category.value,
                                        party = res.party,
                                        notes = res.notes.ifBlank { "Scanned thermal invoice bill" },
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                    database.transactionDao().insertTransaction(newTx)
                                    isScanning = false
                                    isSaved = true
                                    onNavigateBack()
                                }
                            },
                            enabled = parsedResult?.amount != null && !isSaved,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CreditGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("save_scanned_receipt_button")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Confirm & Append Ledger",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // --- DIALOGS FOR MANUAL OVERRIDES ---
    if (showAmountDialog) {
        var tempAmount by remember { mutableStateOf(parsedResult?.amount?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showAmountDialog = false },
            title = { Text(TranslationManager.string("dialog_amt_title")) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = tempAmount,
                    onValueChange = { tempAmount = it },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    placeholder = { Text("Enter correct amount") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = tempAmount.toDoubleOrNull()
                    parsedResult = parsedResult?.copy(amount = amt)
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

    if (showTypeDialog) {
        val currentType = parsedResult?.type ?: TransactionType.DEBIT
        AlertDialog(
            onDismissRequest = { showTypeDialog = false },
            title = { Text(TranslationManager.string("dialog_type_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                parsedResult = parsedResult?.copy(type = TransactionType.DEBIT)
                                showTypeDialog = false
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = currentType == TransactionType.DEBIT,
                            onClick = {
                                parsedResult = parsedResult?.copy(type = TransactionType.DEBIT)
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
                                parsedResult = parsedResult?.copy(type = TransactionType.CREDIT)
                                showTypeDialog = false
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = currentType == TransactionType.CREDIT,
                            onClick = {
                                parsedResult = parsedResult?.copy(type = TransactionType.CREDIT)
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

    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(TranslationManager.string("dialog_cat_title")) },
            text = {
                Box(modifier = Modifier.height(260.dp)) {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TransactionCategory.values().toList()) { cat ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (parsedResult?.category == cat) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        parsedResult = parsedResult?.copy(category = cat)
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

    if (showPartyDialog) {
        var tempParty by remember { mutableStateOf(parsedResult?.party ?: "") }
        AlertDialog(
            onDismissRequest = { showPartyDialog = false },
            title = { Text(TranslationManager.string("dialog_party_title")) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = tempParty,
                    onValueChange = { tempParty = it },
                    placeholder = { Text("Enter name of person/merchant") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    parsedResult = parsedResult?.copy(party = tempParty.ifBlank { null })
                    showPartyDialog = false
                }) {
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
