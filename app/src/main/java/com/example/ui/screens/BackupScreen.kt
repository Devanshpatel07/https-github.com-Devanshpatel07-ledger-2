package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.Purple40
import com.example.ui.theme.AppTextDark
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.BackupRestoreManager
import com.example.utils.BackupRecord
import com.example.utils.TranslationManager
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()

    val sharedPrefs = remember { context.getSharedPreferences("khata_backup", Context.MODE_PRIVATE) }
    
    // Core states
    var isBackingUp by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var triggerEmailStatus by remember { mutableStateOf(false) }
    
    var lastBackupText by remember { mutableStateOf("") }
    var backupHistoryList by remember { mutableStateOf(listOf<BackupRecord>()) }
    
    // Pref states for Auto Backup
    var autoBackupEnabled by remember {
        mutableStateOf(sharedPrefs.getBoolean("autobackup_enabled", false))
    }
    var autoBackupSchedule by remember {
        mutableStateOf(sharedPrefs.getString("autobackup_schedule", "Daily") ?: "Daily")
    }
    
    // Choose format for email export
    var selectedEmailFormat by remember { mutableStateOf("JSON") }
    
    // Google Signin chooser simulation state inside backup screen
    var showGoogleAccountChooser by remember { mutableStateOf(false) }
    
    // Restore point confirmation state
    var selectedRestorePoint by remember { mutableStateOf<BackupRecord?>(null) }
    
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    // Reload backup data & history list
    fun refreshBackupDashboard() {
        val lastDateStr = sharedPrefs.getString("last_drive_backup", null)
        val lastSizeKb = sharedPrefs.getFloat("last_backup_size", 0f)
        
        lastBackupText = if (lastDateStr != null) {
            "Last on: $lastDateStr (${String.format(Locale.getDefault(), "%.2f", lastSizeKb)} KB)"
        } else {
            "No cloud backups found on Drive"
        }
        
        backupHistoryList = BackupRestoreManager.getBackupHistory(context)
    }

    LaunchedEffect(Unit) {
        refreshBackupDashboard()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Backup & Restore Vault",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = AppTextDark
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_backup")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppTextDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            
            // -------------------------------------------------------------
            // SECTION 1: GOOGLE ACCOUNT INTEGRATION CARD
            // -------------------------------------------------------------
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4285F4)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                        }
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Workspace Connection",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTextDark
                            )
                            
                            val statusLabel = if (currentUser != null) {
                                currentUser!!.email
                            } else {
                                "Unlinked Guest Account"
                            }
                            
                            Text(
                                text = statusLabel,
                                fontSize = 12.sp,
                                color = AppTextDark.copy(alpha = 0.7f),
                                modifier = Modifier.testTag("signed_in_google_email")
                            )
                        }
                        
                        if (currentUser != null) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active Session",
                                tint = CreditGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    
                    HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showGoogleAccountChooser = true },
                            modifier = Modifier.testTag("switch_google_account_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (currentUser == null) "Link Google Account" else "Switch Google Account",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // SECTION 2: MANUAL CLOUD BACKUP & RESTORE TRIGGERS
            // -------------------------------------------------------------
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = Purple40,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Manual Google Drive Backups",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTextDark
                        )
                    }

                    Text(
                        text = "Manually export your secure financial ledger to your authenticated Google Workspace App Data folder.",
                        fontSize = 11.sp,
                        color = AppTextDark.copy(alpha = 0.65f),
                        lineHeight = 15.sp
                    )
                    
                    // Backup Status & Size Info Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ItemBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Purple40,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lastBackupText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTextDark.copy(alpha = 0.85f),
                                modifier = Modifier.testTag("backup_last_status_label")
                            )
                        }
                    }

                    if (isBackingUp || isRestoring) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = Purple40, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isBackingUp) "Executing encrypted stream upload..." else "Downloading cloud backup target...",
                                color = Purple40,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isRestoring = true
                                    coroutineScope.launch {
                                        val token = currentUser?.jwtToken
                                        val success = BackupRestoreManager.restoreFromGoogleDrive(context, token)
                                        isRestoring = false
                                        if (success) {
                                            viewModel.triggerAutoBackupIfNeeded(context)
                                            Toast.makeText(context, "Cloud restore executed successfully!", Toast.LENGTH_LONG).show()
                                            refreshBackupDashboard()
                                        } else {
                                            Toast.makeText(context, "No backup file found, or connection failed.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Purple40),
                                border = BorderStroke(1.5.dp, Purple40),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("restore_drive_button")
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            
                            Button(
                                onClick = {
                                    isBackingUp = true
                                    coroutineScope.launch {
                                        val token = currentUser?.jwtToken
                                        val success = BackupRestoreManager.uploadToGoogleDrive(context, token)
                                        isBackingUp = false
                                        if (success) {
                                            Toast.makeText(context, "Manually uploaded backup to Google Drive!", Toast.LENGTH_SHORT).show()
                                            refreshBackupDashboard()
                                        } else {
                                            Toast.makeText(context, "Backup failed. Verify Google token.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Purple40),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("backup_drive_button")
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup Now", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // SECTION 3: AUTOMATIC BACKUP CONFIGURATION
            // -------------------------------------------------------------
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timelapse,
                                contentDescription = null,
                                tint = Purple40,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Automatic Cloud Synchronization",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTextDark
                            )
                        }
                        
                        Switch(
                            checked = autoBackupEnabled,
                            onCheckedChange = { isChecked ->
                                autoBackupEnabled = isChecked
                                sharedPrefs.edit().putBoolean("autobackup_enabled", isChecked).apply()
                                Toast.makeText(context, if (isChecked) "Auto-Backup Enabled" else "Auto-Backup Disabled", Toast.LENGTH_SHORT).show()
                                viewModel.triggerAutoBackupIfNeeded(context)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Purple40
                            ),
                            modifier = Modifier.testTag("autobackup_toggle")
                        )
                    }

                    Text(
                        text = "Toggle to automatically back up modifications in your account. Backups run silently in the background when modifications are saved.",
                        fontSize = 11.sp,
                        color = AppTextDark.copy(alpha = 0.65f),
                        lineHeight = 15.sp
                    )

                    if (autoBackupEnabled) {
                        HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))
                        
                        Text(
                            text = "Backup Interval Frequency:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTextDark
                        )

                        val schedules = listOf("Daily", "Weekly", "Monthly")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            schedules.forEach { freq ->
                                val isSelected = autoBackupSchedule == freq
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) Purple40 else ItemBg)
                                        .border(
                                            1.dp,
                                            if (isSelected) Purple40 else BorderColor,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            autoBackupSchedule = freq
                                            sharedPrefs.edit().putString("autobackup_schedule", freq).apply()
                                            Toast.makeText(context, "Assigned auto-backup interval to $freq", Toast.LENGTH_SHORT).show()
                                            viewModel.triggerAutoBackupIfNeeded(context)
                                        }
                                        .padding(vertical = 10.dp)
                                        .testTag("autobackup_option_$freq"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = freq,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else AppTextDark.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // SECTION 4: EMAIL BACKUP EXPORT SYSTEM
            // -------------------------------------------------------------
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = Purple40,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Email Backup & Export",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTextDark
                        )
                    }

                    Text(
                        text = "Build a local data backup file (JSON, CSV statement, or compressed ZIP) and draft an email attaching the file securely.",
                        fontSize = 11.sp,
                        color = AppTextDark.copy(alpha = 0.65f),
                        lineHeight = 15.sp
                    )

                    HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))
                    
                    Text(
                        text = "Select Export File Format:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTextDark
                    )

                    val formats = listOf("JSON", "CSV", "ZIP")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        formats.forEach { fmt ->
                            val isSelected = selectedEmailFormat == fmt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Purple40 else ItemBg)
                                    .border(
                                        1.dp,
                                        if (isSelected) Purple40 else BorderColor,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedEmailFormat = fmt }
                                    .padding(vertical = 10.dp)
                                    .testTag("email_format_option_$fmt"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fmt,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else AppTextDark.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val jsonData = BackupRestoreManager.exportLedgerToJson(context)
                                    val fileToWrite: File
                                    val mimeType: String
                                    
                                    when (selectedEmailFormat) {
                                        "CSV" -> {
                                            val csvData = BackupRestoreManager.exportLedgerToCsv(context)
                                            fileToWrite = File(context.cacheDir, "khata_ledger_backup.csv")
                                            fileToWrite.writeText(csvData)
                                            mimeType = "text/csv"
                                            BackupRestoreManager.saveBackupToHistory(context, "Email Export (CSV)", csvData, "CSV", 12)
                                        }
                                        "ZIP" -> {
                                            fileToWrite = BackupRestoreManager.createZipFile(context, jsonData, "khata_ledger_backup.json")
                                            mimeType = "application/zip"
                                            BackupRestoreManager.saveBackupToHistory(context, "Email Export (ZIP)", jsonData, "ZIP", 12)
                                        }
                                        else -> { // JSON
                                            fileToWrite = File(context.cacheDir, "khata_ledger_backup.json")
                                            fileToWrite.writeText(jsonData)
                                            mimeType = "application/json"
                                            BackupRestoreManager.saveBackupToHistory(context, "Email Export (JSON)", jsonData, "JSON", 12)
                                        }
                                    }
                                    
                                    val fileUri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "com.example.fileprovider",
                                        fileToWrite
                                    )
                                    
                                    val emailIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = mimeType
                                        putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(currentUser?.email ?: ""))
                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "Secure Financial Ledger Backup - Khata")
                                        putExtra(
                                            android.content.Intent.EXTRA_TEXT,
                                            "Hello,\n\nPlease find attached the exported financial ledger data containing transactions and customer directories in $selectedEmailFormat format.\n\nKeep this file highly confidential as it can be re-imported into the Khata Ledger application at any time to recover database integrity.\n\nBest regards,\nKhata Backup System"
                                        )
                                        putExtra(android.content.Intent.EXTRA_STREAM, fileUri)
                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    
                                    context.startActivity(android.content.Intent.createChooser(emailIntent, "Send Draft Backup Email"))
                                    refreshBackupDashboard()
                                    Toast.makeText(context, "Email draft generated successfully!", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Failed to compile export file.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("email_backup_action")
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Draft Email Backup (${selectedEmailFormat})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // SECTION 5: BACKUP HISTORY & SELECTION LIST
            // -------------------------------------------------------------
            Text(
                text = "Backup Point History",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AppTextDark,
                modifier = Modifier.padding(top = 6.dp)
            )

            if (backupHistoryList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = AppTextDark.copy(alpha = 0.4f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No recorded backup history.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppTextDark.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    backupHistoryList.forEach { record ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ItemBg),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(AvatarBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                record.storageType.contains("Drive") -> Icons.Default.CloudQueue
                                                else -> Icons.Default.AlternateEmail
                                            },
                                            contentDescription = null,
                                            tint = Purple40,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    
                                    Column {
                                        Text(
                                            text = record.storageType,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppTextDark
                                        )
                                        Text(
                                            text = "${dateFormatter.format(Date(record.timestamp))} • ${record.sizeKb} KB",
                                            fontSize = 11.sp,
                                            color = AppTextDark.copy(alpha = 0.6f)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            selectedRestorePoint = record
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("history_restore_${record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SettingsBackupRestore,
                                            contentDescription = "Restore this snapshot",
                                            tint = Purple40,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    
                                    IconButton(
                                        onClick = {
                                            BackupRestoreManager.deleteBackupRecord(context, record.id)
                                            Toast.makeText(context, "Snapshot deleted.", Toast.LENGTH_SHORT).show()
                                            refreshBackupDashboard()
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("history_delete_${record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete snapshot reference",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------
    // INTERACTIVE SUB-COMPONENTS/DIALOGS
    // -------------------------------------------------------------

    // 1. Google Account Chooser Dialog Simulation
    if (showGoogleAccountChooser) {
        val accounts = listOf(
            Triple("Dev Patel", "pateldevansh453@gmail.com", "👤"),
            Triple("Sophia Chen", "sophia.chen@gmail.com", "🦊"),
            Triple("Kiara Malik", "kiara.malik@gmail.com", "🦉")
        )
        AlertDialog(
            onDismissRequest = { showGoogleAccountChooser = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "G",
                        color = Color(0xFF4285F4),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Choose Google Account",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    accounts.forEach { (name, email, avatar) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showGoogleAccountChooser = false
                                    viewModel.authenticateGoogleUser(email, name, avatar)
                                    Toast.makeText(context, "Linked Google Account: $email", Toast.LENGTH_SHORT).show()
                                    refreshBackupDashboard()
                                }
                                .testTag("select_account_${email.substringBefore("@")}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ItemBg),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AvatarBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = avatar, fontSize = 20.sp)
                                }
                                
                                Column {
                                    Text(
                                        text = name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = email,
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoogleAccountChooser = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 2. Restore Warning Dialog before Replacing Device Data
    if (selectedRestorePoint != null) {
        val record = selectedRestorePoint!!
        AlertDialog(
            onDismissRequest = { selectedRestorePoint = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Restore Ledger Point?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to restore the backup of snapshot logged on ${dateFormatter.format(Date(record.timestamp))}?\n\nThis will completely replace all your devices' current transaction ledgers and customer folders! This operation cannot be undone.",
                    fontSize = 13.sp,
                    color = Color.DarkGray,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val payload = record.content
                        selectedRestorePoint = null
                        isRestoring = true
                        coroutineScope.launch {
                            val ok = BackupRestoreManager.importLedgerFromJson(context, payload)
                            isRestoring = false
                            if (ok) {
                                // Trigger update refresh in ViewModel/UI
                                viewModel.triggerAutoBackupIfNeeded(context)
                                Toast.makeText(context, "State successfully restored to selected point!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Restoration failure. Check file coherence.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_restore_dialog_btn")
                ) {
                    Text("Confirm Replace", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRestorePoint = null }) {
                    Text("Cancel", color = Color.DarkGray)
                }
            }
        )
    }
}
