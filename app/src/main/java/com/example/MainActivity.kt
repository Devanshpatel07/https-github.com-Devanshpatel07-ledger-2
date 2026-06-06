package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SmartEntryScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TransactionListScreen
import com.example.ui.screens.ContactsLedgerScreen
import com.example.ui.screens.PersonDetailScreen
import com.example.ui.screens.PhotoScanScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProfileScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TransactionViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TransactionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePref by viewModel.themePreference.collectAsState()
            MyApplicationTheme(themePref = themePref) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "dashboard"
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToDetail = { txId ->
                                    navController.navigate("transaction_detail/$txId")
                                },
                                onNavigateToAll = {
                                    navController.navigate("transaction_list")
                                },
                                onOpenSmartEntry = {
                                    viewModel.clearSmartEntry()
                                    navController.navigate("smart_entry")
                                },
                                onNavigateToContacts = {
                                    navController.navigate("contacts_ledger")
                                },
                                onNavigateToPhotoScan = {
                                    navController.navigate("photoscan")
                                },
                                onNavigateToBackup = {
                                    navController.navigate("backup")
                                },
                                onNavigateToProfile = {
                                    val session = viewModel.currentUser.value
                                    if (session != null) {
                                        navController.navigate("profile")
                                    } else {
                                        navController.navigate("auth")
                                    }
                                }
                            )
                        }

                        composable("auth") {
                            AuthScreen(
                                viewModel = viewModel,
                                onAuthSuccess = {
                                    navController.navigate("dashboard") {
                                        popUpTo("dashboard") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("profile") {
                            ProfileScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onLogout = {
                                    navController.navigate("auth") {
                                        popUpTo("dashboard") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("smart_entry") {
                            SmartEntryScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("transaction_list") {
                            TransactionListScreen(
                                viewModel = viewModel,
                                onNavigateToDetail = { txId ->
                                    navController.navigate("transaction_detail/$txId")
                                },
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "transaction_detail/{txId}",
                            arguments = listOf(navArgument("txId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val txId = backStackEntry.arguments?.getString("txId") ?: ""
                            TransactionDetailScreen(
                                transactionId = txId,
                                viewModel = viewModel,
                                onNavigateToEdit = {
                                    navController.navigate("smart_entry")
                                },
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("contacts_ledger") {
                            ContactsLedgerScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onNavigateToPerson = { personName ->
                                    navController.navigate("person_ledger/$personName")
                                },
                                onNavigateToSmartEntry = { prefilledParty ->
                                    viewModel.clearSmartEntry()
                                    if (prefilledParty.isNotEmpty()) {
                                        viewModel.updateParsedParty(prefilledParty)
                                    }
                                    navController.navigate("smart_entry")
                                },
                                onNavigateToPhotoScan = { prefilledParty ->
                                    viewModel.clearSmartEntry()
                                    if (prefilledParty.isNotEmpty()) {
                                        viewModel.updateParsedParty(prefilledParty)
                                    }
                                    navController.navigate("photoscan")
                                }
                            )
                        }

                        composable(
                            route = "person_ledger/{personName}",
                            arguments = listOf(navArgument("personName") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val personName = backStackEntry.arguments?.getString("personName") ?: ""
                            PersonDetailScreen(
                                personName = personName,
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onNavigateToDetail = { txId ->
                                    navController.navigate("transaction_detail/$txId")
                                },
                                onNavigateToSmartEntry = {
                                    navController.navigate("smart_entry")
                                }
                            )
                        }

                        composable("photoscan") {
                            PhotoScanScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("backup") {
                            BackupScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
