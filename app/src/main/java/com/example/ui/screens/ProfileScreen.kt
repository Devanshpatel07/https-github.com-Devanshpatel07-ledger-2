package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ItemBg
import com.example.ui.theme.Purple40
import com.example.ui.theme.AppTextDark
import com.example.ui.theme.BorderColor
import com.example.ui.viewmodel.TransactionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: TransactionViewModel,
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()

    var isEditMode by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    
    val avatarOptions = listOf("👤", "🦊", "🦁", "🐢", "🐨", "🦉", "🚀", "🎨")
    var selectedAvatar by remember { mutableStateOf("👤") }

    var showPasswordDialog by remember { mutableStateOf(false) }

    // Init values
    LaunchedEffect(currentUser) {
        currentUser?.let {
            name = it.name
            email = it.email
            phone = it.phone
            selectedAvatar = it.avatarUrl
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_profile")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (currentUser != null) {
                        if (isEditMode) {
                            IconButton(
                                onClick = {
                                    viewModel.updateProfile(name, email, phone, selectedAvatar)
                                    isEditMode = false
                                },
                                modifier = Modifier.testTag("save_profile")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Save Changes", tint = Purple40)
                            }
                        } else {
                            IconButton(onClick = { isEditMode = true }, modifier = Modifier.testTag("edit_profile_btn")) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = Purple40)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        val scrollState = androidx.compose.foundation.rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (currentUser == null) {
                // Not authenticated fallback
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No active user session found.", style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onLogout) {
                            Text("Go to Login")
                        }
                    }
                }
            } else {
                // Profile Avatar Container
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(ItemBg)
                        .border(1.dp, Color.LightGray, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = selectedAvatar, fontSize = 48.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isEditMode) {
                    // Avatar selector
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Choose Avatar Image",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF49454F)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(avatarOptions) { avatar ->
                                val isSelected = selectedAvatar == avatar
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Purple40 else ItemBg)
                                        .border(2.dp, if (isSelected) Purple40 else Color.LightGray, CircleShape)
                                        .clickable { selectedAvatar = avatar },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = avatar, fontSize = 22.sp)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("edit_name")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("edit_email")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("edit_phone")
                    )
                } else {
                    // Display Mode
                    Text(
                        text = currentUser!!.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppTextDark
                    )
                    
                    Text(
                        text = "@" + currentUser!!.username,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTextDark.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(color = BorderColor.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = AppTextDark.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Email", fontSize = 11.sp, color = AppTextDark.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text(currentUser!!.email, fontSize = 14.sp, color = AppTextDark)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = AppTextDark.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Phone", fontSize = 11.sp, color = AppTextDark.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text(currentUser!!.phone, fontSize = 14.sp, color = AppTextDark)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AppTextDark.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Security Certificate", fontSize = 11.sp, color = AppTextDark.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
                            Text("JWT Token Authenticated", fontSize = 14.sp, color = AppTextDark)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action buttons
                if (!isEditMode) {
                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("change_password_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Purple40),
                        border = borderStroke()
                    ) {
                        Icon(Icons.Default.Cached, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Change Security Password", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Secure Sign Out", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        var tempPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Update Password") },
            text = {
                OutlinedTextField(
                    value = tempPass,
                    onValueChange = { tempPass = it },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("change_password_input")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempPass.isNotBlank()) {
                        viewModel.changePassword(tempPass)
                    }
                    showPasswordDialog = false
                }, modifier = Modifier.testTag("confirm_change_password")) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun borderStroke() = BorderStroke(1.dp, BorderColor)
