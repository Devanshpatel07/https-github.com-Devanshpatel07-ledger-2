package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.TransactionEntity
import com.example.db.TransactionRepository
import com.example.db.UserEntity
import com.example.db.PartyEntity
import com.example.parser.SmartEntryParser
import com.example.types.ParsedEntry
import com.example.types.TransactionCategory
import com.example.types.TransactionType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.util.Calendar
import java.util.UUID

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransactionRepository
    private val speechRecognizer: SpeechRecognizer?

    // --- Authentication state ---
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser = _currentUser.asStateFlow()

    // --- Party state ---
    private val _allParties = MutableStateFlow<List<PartyEntity>>(emptyList())
    val allParties = _allParties.asStateFlow()

    // --- Temporary attached photo flow ---
    private val _currentPhotoPath = MutableStateFlow<String?>(null)
    val currentPhotoPath = _currentPhotoPath.asStateFlow()

    // --- Persistent Theme preferences ---
    private val _themePreference = MutableStateFlow("system") // "system", "light", "dark"
    val themePreference = _themePreference.asStateFlow()

    fun setThemePreference(pref: String) {
        _themePreference.value = pref
        getApplication<Application>()
            .getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_pref", pref)
            .apply()
    }

    // --- Date search details ---
    private val _dateFilterMode = MutableStateFlow("All") // "All", "Daily", "Weekly", "Monthly", "Yearly", "Custom"
    val dateFilterMode = _dateFilterMode.asStateFlow()

    private val _startDateFilter = MutableStateFlow<Long?>(null)
    val startDateFilter = _startDateFilter.asStateFlow()

    private val _endDateFilter = MutableStateFlow<Long?>(null)
    val endDateFilter = _endDateFilter.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TransactionRepository(
            database.transactionDao(),
            database.userDao(),
            database.partyDao()
        )
        
        speechRecognizer = if (SpeechRecognizer.isRecognitionAvailable(application)) {
            SpeechRecognizer.createSpeechRecognizer(application)
        } else {
            null
        }

        // Initialize persistent theme preference
        _themePreference.value = application.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            .getString("theme_pref", "system") ?: "system"

        // Initialize active user session if exists
        viewModelScope.launch {
            val user = repository.getAnyUser()
            _currentUser.value = user
        }

        // Observe parties
        viewModelScope.launch {
            repository.allParties.collect {
                _allParties.value = it
            }
        }

        // Trigger automatic backup check on startup
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500L)
            triggerAutoBackupIfNeeded(application)
        }
    }

    // --- Transactions flow ---
    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Search & Filter state ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow("All") // "All", "Expenses", "Income"
    val filterType = _filterType.asStateFlow()

    private val _filterCategory = MutableStateFlow<String?>(null) // null for All, or category.value
    val filterCategory = _filterCategory.asStateFlow()

    private val dateFilterCombo = combine(_dateFilterMode, _startDateFilter, _endDateFilter) { dm, s, e ->
        Triple(dm, s, e)
    }

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        allTransactions,
        _searchQuery,
        _filterType,
        _filterCategory,
        dateFilterCombo
    ) { txs, query, type, cat, dateCombo ->
        val dateMode = dateCombo.first
        val start = dateCombo.second
        val end = dateCombo.third
        txs.filter { tx ->
            val matchesQuery = query.isEmpty() || 
                    tx.notes.contains(query, ignoreCase = true) || 
                    (tx.party != null && tx.party.contains(query, ignoreCase = true))
            
            val matchesType = when (type) {
                "Expenses" -> tx.type == "debit"
                "Income" -> tx.type == "credit"
                else -> true
            }

            val matchesCat = cat == null || tx.category == cat

            val matchesDate = when (dateMode) {
                "Daily" -> {
                    val cal1 = Calendar.getInstance()
                    val cal2 = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                    cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
                }
                "Weekly" -> {
                    val boundary = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
                    tx.timestamp >= boundary
                }
                "Monthly" -> {
                    val boundary = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
                    tx.timestamp >= boundary
                }
                "Yearly" -> {
                    val boundary = System.currentTimeMillis() - (365 * 24 * 60 * 60 * 1000L)
                    tx.timestamp >= boundary
                }
                "Custom" -> {
                    val s = start ?: 0L
                    val e = end ?: Long.MAX_VALUE
                    tx.timestamp in s..e
                }
                else -> true
            }

            matchesQuery && matchesType && matchesCat && matchesDate
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Derived metrics for Dashboard (using combine) ---
    val dashboardMetrics: StateFlow<DashboardMetrics> = allTransactions.combine(filteredTransactions) { all, _ ->
        var totalIn = 0.0
        var totalOut = 0.0
        for (tx in all) {
            if (tx.type == "credit") {
                totalIn += tx.amount
            } else {
                totalOut += tx.amount
            }
        }
        val netPosition = totalIn - totalOut

        // Top 3 categories by spend in this calendar month
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthlySpendByCategory = all.filter { tx ->
            val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            tx.type == "debit" &&
                    txCal.get(Calendar.MONTH) == currentMonth &&
                    txCal.get(Calendar.YEAR) == currentYear
        }.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
            .take(3)
            .map { (catVal, amt) ->
                CategorySpend(TransactionCategory.fromValue(catVal), amt)
            }

        DashboardMetrics(
            netPosition = netPosition,
            totalIn = totalIn,
            totalOut = totalOut,
            transactionCount = all.size,
            top3Categories = monthlySpendByCategory
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    // --- Smart entry states ---
    private val _smartEntryText = MutableStateFlow("")
    val smartEntryText = _smartEntryText.asStateFlow()

    private val _parsedEntry = MutableStateFlow<ParsedEntry?>(null)
    val parsedEntry = _parsedEntry.asStateFlow()

    private val _confidence = MutableStateFlow("low")
    val confidence = _confidence.asStateFlow()

    // Flag for loading a pre-filled transaction for editing
    private val _editingTransactionId = MutableStateFlow<String?>(null)
    val editingTransactionId = _editingTransactionId.asStateFlow()

    // Flag for tracking currently active/selected ledger records for visual highlights
    private val _selectedTransactionId = MutableStateFlow<String?>(null)
    val selectedTransactionId = _selectedTransactionId.asStateFlow()

    fun selectTransaction(id: String?) {
        _selectedTransactionId.value = id
    }

    // --- Voice speaking states ---
    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()

    private val _voiceErrorMessage = MutableStateFlow<String?>(null)
    val voiceErrorMessage = _voiceErrorMessage.asStateFlow()

    // --- Undo action properties ---
    private var recentlyDeletedTransaction: TransactionEntity? = null
    private var undoJob: Job? = null
    private val _showUndoPrompt = MutableStateFlow(false)
    val showUndoPrompt = _showUndoPrompt.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateFilterType(type: String) {
        _filterType.value = type
    }

    fun updateFilterCategory(categoryValue: String?) {
        _filterCategory.value = categoryValue
    }

    fun updateDateFilterMode(mode: String) {
        _dateFilterMode.value = mode
    }

    fun updateDateRange(start: Long?, end: Long?) {
        _startDateFilter.value = start
        _endDateFilter.value = end
    }

    fun onSmartEntryTextChange(text: String) {
        _smartEntryText.value = text
        if (text.isEmpty()) {
            _parsedEntry.value = null
            _confidence.value = "low"
        } else {
            val parsed = SmartEntryParser.parseEntry(text)
            _parsedEntry.value = parsed
            _confidence.value = SmartEntryParser.getParseConfidence(text, parsed)
        }
    }

    fun updateParsedAmount(amount: Double?) {
        _parsedEntry.value = _parsedEntry.value?.copy(amount = amount)
        updateConfidenceAfterOverride()
    }

    fun updateParsedType(type: TransactionType) {
        _parsedEntry.value = _parsedEntry.value?.copy(type = type)
        updateConfidenceAfterOverride()
    }

    fun updateParsedCategory(category: TransactionCategory) {
        _parsedEntry.value = _parsedEntry.value?.copy(category = category)
        updateConfidenceAfterOverride()
    }

    fun updateParsedParty(party: String?) {
        _parsedEntry.value = _parsedEntry.value?.copy(party = party)
        updateConfidenceAfterOverride()
    }

    fun updatePhotoPath(path: String?) {
        _currentPhotoPath.value = path
    }

    private fun updateConfidenceAfterOverride() {
        val currentParsed = _parsedEntry.value ?: return
        _confidence.value = SmartEntryParser.getParseConfidence(_smartEntryText.value, currentParsed)
    }

    fun clearSmartEntry() {
        _smartEntryText.value = ""
        _parsedEntry.value = null
        _confidence.value = "low"
        _editingTransactionId.value = null
        _selectedTransactionId.value = null
        _currentPhotoPath.value = null
    }

    fun loadTransactionForEditing(entity: TransactionEntity) {
        _editingTransactionId.value = entity.id
        _smartEntryText.value = entity.notes
        _parsedEntry.value = entity.toParsedEntry()
        _currentPhotoPath.value = entity.photoPath
        _confidence.value = SmartEntryParser.getParseConfidence(entity.notes, entity.toParsedEntry())
    }

    // Save parse entry to Room db
    fun saveEntry(): Boolean {
        val parsed = _parsedEntry.value ?: return false
        val amt = parsed.amount ?: return false // cannot save without amount
        val now = System.currentTimeMillis()
        val editId = _editingTransactionId.value
        val user = _currentUser.value?.name ?: "Guest"
        val attachedPhotoPath = _currentPhotoPath.value

        viewModelScope.launch {
            if (editId != null) {
                // Fetch editing details first to preserve created time
                val existing = repository.getTransactionById(editId)
                if (existing != null) {
                    val updated = TransactionEntity(
                        id = editId,
                        timestamp = existing.timestamp,
                        amount = amt,
                        type = parsed.type.value,
                        category = parsed.category.value,
                        party = parsed.party,
                        notes = parsed.notes,
                        photoPath = attachedPhotoPath ?: existing.photoPath,
                        createdBy = existing.createdBy ?: user,
                        createdAt = existing.createdAt,
                        updatedAt = now
                    )
                    repository.update(updated)
                }
            } else {
                val newTx = TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    timestamp = now,
                    amount = amt,
                    type = parsed.type.value,
                    category = parsed.category.value,
                    party = parsed.party,
                    notes = parsed.notes,
                    photoPath = attachedPhotoPath,
                    createdBy = user,
                    createdAt = now,
                    updatedAt = now
                )
                repository.insert(newTx)
                
                // Smart suggestion: if party name is entered but party is NOT in the parties table yet, auto-create a party
                val partyName = parsed.party?.trim()
                if (!partyName.isNullOrEmpty()) {
                    val existingParty = repository.getPartyByName(partyName)
                    if (existingParty == null) {
                        repository.insertParty(
                            PartyEntity(
                                id = UUID.randomUUID().toString(),
                                name = partyName,
                                mobileNumber = "",
                                address = "",
                                notes = "Auto-created from ledger entry",
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
            triggerAutoBackupIfNeeded(getApplication())
            clearSmartEntry()
        }
        return true
    }

    fun insertTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.insert(transaction)
            triggerAutoBackupIfNeeded(getApplication())
        }
    }

    // Delete transaction with UNDO support (3 seconds)
    fun deleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.delete(entity)
            recentlyDeletedTransaction = entity
            _showUndoPrompt.value = true
            triggerAutoBackupIfNeeded(getApplication())
            
            undoJob?.cancel()
            undoJob = viewModelScope.launch {
                delay(3000)
                _showUndoPrompt.value = false
                recentlyDeletedTransaction = null
            }
        }
    }

    fun undoDelete() {
        val tx = recentlyDeletedTransaction ?: return
        viewModelScope.launch {
            repository.insert(tx)
            _showUndoPrompt.value = false
            recentlyDeletedTransaction = null
            undoJob?.cancel()
            triggerAutoBackupIfNeeded(getApplication())
        }
    }

    fun triggerAutoBackupIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences("khata_backup", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("autobackup_enabled", false)
        val schedule = prefs.getString("autobackup_schedule", "Off")
        if (isEnabled && schedule != null && schedule != "Off") {
            val lastBackupTime = prefs.getLong("last_backup_timestamp_ms", 0L)
            val now = System.currentTimeMillis()
            val intervalMs = when (schedule) {
                "Daily" -> 86400000L
                "Weekly" -> 604800000L
                "Monthly" -> 2592000000L
                else -> 0L
            }
            if (now - lastBackupTime >= intervalMs || lastBackupTime == 0L) {
                viewModelScope.launch {
                    try {
                        val success = com.example.utils.BackupRestoreManager.uploadAutoBackup(context)
                        if (success) {
                            prefs.edit().putLong("last_backup_timestamp_ms", now).apply()
                            Log.d("AutoBackup", "Scheduled auto-backup succeeded for schedule: $schedule")
                        }
                    } catch (e: Exception) {
                        Log.e("AutoBackup", "Scheduled auto-backup failed", e)
                    }
                }
            }
        }
    }

    // --- Authentication management ---
    fun registerUser(username: String, name: String, email: String, phone: String, passwordHash: String, avatarUrl: String) {
        viewModelScope.launch {
            val user = UserEntity(
                id = UUID.randomUUID().toString(),
                username = username,
                name = name,
                email = email,
                phone = phone,
                passwordHash = passwordHash,
                avatarUrl = avatarUrl,
                jwtToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.${username}.${name}", // Simulated industry standard JWT token!
                createdAt = System.currentTimeMillis()
            )
            repository.insertUser(user)
            _currentUser.value = user
        }
    }

    fun authenticateGoogleUser(email: String, name: String, avatarUrl: String) {
        viewModelScope.launch {
            val username = email.substringBefore("@")
            val existingUser = repository.getUserByUsername(username)
            if (existingUser != null) {
                _currentUser.value = existingUser
            } else {
                val googleUser = UserEntity(
                    id = UUID.randomUUID().toString(),
                    username = username,
                    name = name,
                    email = email,
                    phone = "+1 555-google",
                    passwordHash = "google_oauth_completed_secure_token",
                    avatarUrl = avatarUrl,
                    jwtToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.google.${username}.${name}",
                    createdAt = System.currentTimeMillis()
                )
                repository.insertUser(googleUser)
                _currentUser.value = googleUser
            }
        }
    }

    suspend fun loginUser(username: String, passwordHash: String): Boolean {
        val user = repository.getUserByUsername(username)
        return if (user != null && user.passwordHash == passwordHash) {
            _currentUser.value = user
            true
        } else {
            false
        }
    }

    fun logout() {
        viewModelScope.launch {
            _currentUser.value = null
        }
    }

    fun updateProfile(name: String, email: String, phone: String, avatarUrl: String) {
        val current = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(
                name = name,
                email = email,
                phone = phone,
                avatarUrl = avatarUrl
            )
            repository.updateUser(updated)
            _currentUser.value = updated
        }
    }

    fun changePassword(newPasswordHash: String) {
        val current = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = current.copy(passwordHash = newPasswordHash)
            repository.updateUser(updated)
            _currentUser.value = updated
        }
    }

    // --- Party Management CRUD methods ---
    fun createParty(name: String, mobile: String, address: String, notes: String) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val party = PartyEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                mobileNumber = mobile,
                address = address,
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
            repository.insertParty(party)
        }
    }

    fun updateParty(id: String, name: String, mobile: String, address: String, notes: String) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val existing = repository.getPartyById(id)
            if (existing != null) {
                val updated = existing.copy(
                    name = name,
                    mobileNumber = mobile,
                    address = address,
                    notes = notes,
                    updatedAt = now
                )
                repository.updateParty(updated)
            }
        }
    }

    fun deleteParty(party: PartyEntity) {
        viewModelScope.launch {
            repository.deleteParty(party)
        }
    }

    // --- Reports Generation & Exporting to CSV ---
    fun exportToCSV(context: Context) {
        val transactions = filteredTransactions.value
        val file = File(context.cacheDir, "ledger_statement.csv")
        try {
            val writer = FileWriter(file)
            writer.append("ID,Date,Party,Amount,Type,Category,CreatedBy,Notes\n")
            for (tx in transactions) {
                val dateStr = com.example.utils.Formatters.formatDate(tx.timestamp)
                val typeStr = if (tx.type == "credit") "INCOME/CREDIT" else "EXPENSE/DEBIT"
                val notesSanitized = tx.notes.replace(",", ";")
                val partySanitized = (tx.party ?: "None").replace(",", ";")
                writer.append("${tx.id},${dateStr},${partySanitized},${tx.amount},${typeStr},${tx.category},${tx.createdBy ?: "Guest"},${notesSanitized}\n")
            }
            writer.flush()
            writer.close()

            // Trigger Share Intent
            val uri = FileProvider.getUriForFile(context, "com.example.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Ledger Statement Export")
                putExtra(Intent.EXTRA_TEXT, "Here is the exported statements from your Khata Ledger.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Ledger CSV File"))
        } catch (e: Exception) {
            Log.e("ExportCSV", "Failed exporting CSV", e)
        }
    }

    fun exportToPDF(context: Context) {
        val transactions = filteredTransactions.value
        val isHindi = com.example.utils.TranslationManager.currentLanguage.value == com.example.utils.AppLanguage.HINDI
        val title = if (isHindi) "खाता बहीखाता विवरण" else "Khata Ledger Statement Report"
        com.example.utils.PdfReportGenerator.generateAndSharePDF(context, transactions, title)
    }

    // --- Voice recognition triggers ---
    fun startListening() {
        if (speechRecognizer == null) {
            _voiceErrorMessage.value = "Speech recognition is not available on this device."
            return
        }
        _voiceErrorMessage.value = null
        _isRecording.value = true

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isRecording.value = false
            }

            override fun onError(error: Int) {
                _isRecording.value = false
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> {
                        Log.d("Voice", "Silent dismiss: No speech matched")
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        _voiceErrorMessage.value = "Microphone permission is required. Enable audio in App Settings."
                    }
                    else -> {
                        Log.d("Voice", "Voice recognition error code: $error")
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                _isRecording.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onSmartEntryTextChange(matches[0])
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onSmartEntryTextChange(matches[0])
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isRecording.value = false
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer?.destroy()
    }
}

data class DashboardMetrics(
    val netPosition: Double = 0.0,
    val totalIn: Double = 0.0,
    val totalOut: Double = 0.0,
    val transactionCount: Int = 0,
    val top3Categories: List<CategorySpend> = emptyList()
)

data class CategorySpend(
    val category: TransactionCategory,
    val amount: Double
)
