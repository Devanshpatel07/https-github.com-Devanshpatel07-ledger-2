package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.NetPositionCard
import com.example.ui.components.TransactionRow
import com.example.ui.theme.AvatarBg
import com.example.ui.theme.BorderColor
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.DeepPurpleText
import com.example.ui.theme.ItemBg
import com.example.ui.theme.NavBg
import com.example.ui.theme.Purple40
import com.example.ui.theme.Pink40
import com.example.ui.viewmodel.TransactionViewModel
import com.example.utils.Formatters
import com.example.utils.AppLanguage
import com.example.utils.TranslationManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TransactionViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToAll: () -> Unit,
    onOpenSmartEntry: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onNavigateToPhotoScan: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allTransactions by viewModel.allTransactions.collectAsState()
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val currentLanguage by TranslationManager.currentLanguage.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    
    val recentTransactions = allTransactions.take(5)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        // K Brand Logo
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Purple40),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "K",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.5).sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Khata",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                            color = Color(0xFF1D1B20),
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                actions = {
                    // Search Button styled inside rounded container
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NavBg)
                            .clickable { onNavigateToAll() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search & Filter Transactions",
                            tint = Color(0xFF49454F),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Profile User Bubble
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NavBg)
                            .clickable { onNavigateToProfile() }
                            .testTag("dashboard_profile_bubble"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Pink40),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentUser?.avatarUrl ?: "👤",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenSmartEntry,
                containerColor = Purple40,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("smart_entry_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardVoice,
                        contentDescription = "Open Smart Voice Entry"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = TranslationManager.string("smart_entry"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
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
            // Pill Language Toggles at top
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppLanguage.values().forEach { lang ->
                        val isSelected = currentLanguage == lang
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Purple40 else NavBg)
                                .clickable { TranslationManager.setLanguage(lang) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("lang_toggle_${lang.code}")
                        ) {
                            Text(
                                text = "${lang.flagEmoji} ${lang.displayName}",
                                color = if (isSelected) Color.White else DeepPurpleText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Net Position Card with Dynamic Labels
            item {
                NetPositionCard(
                    netPosition = metrics.netPosition,
                    totalIn = metrics.totalIn,
                    totalOut = metrics.totalOut,
                    transactionCount = metrics.transactionCount,
                    netPositionLabel = TranslationManager.string("net_position"),
                    creditsLabel = TranslationManager.string("credits"),
                    debitsLabel = TranslationManager.string("debits")
                )
            }

            // Quick Utilities Tools Card Deck (P2P Ledger, Camera Scans, Backups)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "UTILITIES & TOOLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Tool 1: Contacts Ledger Page
                        UtilityToolCard(
                            label = TranslationManager.string("contacts"),
                            icon = Icons.Default.Contacts,
                            color = Purple40,
                            onClick = onNavigateToContacts,
                            modifier = Modifier.weight(1f).testTag("tool_contacts_ledger")
                        )

                        // Tool 2: PhotoScan Scan Receipt
                        UtilityToolCard(
                            label = TranslationManager.string("scan_bill"),
                            icon = Icons.Default.CameraAlt,
                            color = Color(0xFFE040FB),
                            onClick = onNavigateToPhotoScan,
                            modifier = Modifier.weight(1f).testTag("tool_photoscan")
                        )

                        // Tool 3: Google Drive backup settings
                        UtilityToolCard(
                            label = TranslationManager.string("google_drive_backup"),
                            icon = Icons.Default.CloudUpload,
                            color = CreditGreen,
                            onClick = onNavigateToBackup,
                            modifier = Modifier.weight(1f).testTag("tool_backup_settings")
                        )
                    }
                }
            }

            // Top Spends Section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = TranslationManager.string("top_spending"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                    )

                    if (metrics.top3Categories.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = ItemBg),
                            border = BorderStroke(1.dp, BorderColor),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No recorded transactions for this month.",
                                    color = Color(0xFF49454F).copy(alpha = 0.8f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        // Horizontal row for top spends
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(metrics.top3Categories) { categorySpend ->
                                Card(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .testTag("category_card_${categorySpend.category.name}"),
                                    colors = CardDefaults.cardColors(containerColor = ItemBg),
                                    border = BorderStroke(1.dp, BorderColor),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        // Emoji Indicator
                                        Text(
                                            text = categorySpend.category.emoji,
                                            fontSize = 24.sp,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                        
                                        // Name Label
                                        Text(
                                            text = categorySpend.category.displayName,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = Color(0xFF49454F)
                                        )
                                        
                                        Spacer(modifier = Modifier.height(2.dp))
                                        
                                        // Value Label
                                        Text(
                                            text = Formatters.formatCurrency(categorySpend.amount),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF1D1B20)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TranslationManager.string("recent"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    if (recentTransactions.isNotEmpty()) {
                        TextButton(onClick = onNavigateToAll) {
                            Text(
                                text = TranslationManager.string("see_all"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Purple40
                            )
                        }
                    }
                }
            }

            // Recent Transactions Rows
            if (recentTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ItemBg),
                        border = BorderStroke(1.dp, BorderColor),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = TranslationManager.string("empty_ledger"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFF1D1B20)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = TranslationManager.string("empty_ledger_sub"),
                                    color = Color(0xFF49454F),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentTransactions) { tx ->
                    TransactionRow(
                        transaction = tx,
                        onClick = { onNavigateToDetail(tx.id) }
                    )
                }
            }

            // Extra breathing space at bottom
            item {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
fun UtilityToolCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ItemBg),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurpleText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
