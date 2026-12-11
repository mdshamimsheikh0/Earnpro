package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.TransactionEntity
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            )
        }

        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val viewModel = androidx.lifecycle.viewmodel.compose.viewModel<MainViewModel>()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PaySMS Sync & Notification", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Send, contentDescription = "Simulator") },
                    label = { Text("Simulator") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("nav_simulator")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin") },
                    label = { Text("Admin Panel") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("nav_admin")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> DashboardScreen(viewModel)
                1 -> SimulatorScreen(viewModel)
                2 -> AdminScreen(viewModel)
                3 -> SettingsScreen(viewModel)
            }
        }
    }
}

@Composable
fun DashboardScreen(viewModel: MainViewModel) {
    val transactions by viewModel.allTransactions.collectAsState()
    val totalVerified by viewModel.totalVerifiedAmount.collectAsState()
    var filterStatus by remember { mutableStateOf("ALL") }

    val filtered = when (filterStatus) {
        "VERIFIED" -> transactions.filter { it.status == "VERIFIED" }
        "PENDING" -> transactions.filter { it.status == "PENDING" }
        "REJECTED" -> transactions.filter { it.status == "REJECTED" }
        else -> transactions
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Total Verified Amount", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("৳ %.2f".format(totalVerified), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Total Transactions: ${transactions.size}", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterStatus == "ALL",
                onClick = { filterStatus = "ALL" },
                label = { Text("All") },
                modifier = Modifier.testTag("filter_all")
            )
            FilterChip(
                selected = filterStatus == "VERIFIED",
                onClick = { filterStatus = "VERIFIED" },
                label = { Text("Verified") },
                modifier = Modifier.testTag("filter_verified")
            )
            FilterChip(
                selected = filterStatus == "PENDING",
                onClick = { filterStatus = "PENDING" },
                label = { Text("Pending") },
                modifier = Modifier.testTag("filter_pending")
            )
            FilterChip(
                selected = filterStatus == "REJECTED",
                onClick = { filterStatus = "REJECTED" },
                label = { Text("Rejected") },
                modifier = Modifier.testTag("filter_rejected")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No transactions found.", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered) { tx ->
                    TransactionItemCard(tx)
                }
            }
        }
    }
}

@Composable
fun TransactionItemCard(tx: TransactionEntity) {
    val statusColor = when (tx.status) {
        "VERIFIED" -> Color(0xFF2E7D32)
        "PENDING" -> Color(0xFFED6C02)
        else -> Color(0xFFC62828)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (tx.gateway) {
                            "bKash" -> Icons.Default.PhoneAndroid
                            "Nagad" -> Icons.Default.AccountBalanceWallet
                            "Rocket" -> Icons.Default.Speed
                            else -> Icons.Default.Help
                        },
                        contentDescription = tx.gateway,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tx.gateway, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = tx.status,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Amount: ৳ %.2f".format(tx.amount), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
            Text("TrxID: ${tx.trxId}", fontSize = 14.sp, color = Color.DarkGray)
            Text("Sender Phone: ${tx.senderPhone}", fontSize = 14.sp, color = Color.DarkGray)
            Text("Message: ${tx.messageBody}", fontSize = 12.sp, color = Color.Gray, maxLines = 2)

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Source: ${tx.sender}", fontSize = 11.sp, color = Color.Gray)
                Text(if (tx.synced) "Synced to Supabase" else "Offline / Unsynced", fontSize = 11.sp, color = if (tx.synced) Color(0xFF2E7D32) else Color.Red)
            }
        }
    }
}

@Composable
fun SimulatorScreen(viewModel: MainViewModel) {
    var sender by remember { mutableStateOf("bKash") }
    var body by remember { mutableStateOf("You have received Tk 1000.00 from 01712345678. TrxID 9H76K3L2. Fee Tk 0.0.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SMS Simulator (Test Parser & Supabase Sync)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Test incoming SMS from official bKash/Nagad/Rocket numbers (verified automatically) or unofficial numbers (sent to admin pending queue).", style = MaterialTheme.typography.bodyMedium)

        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it },
            label = { Text("Sender (e.g. bKash, Nagad, 16247, or 01800000000)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("simulator_sender")
        )

        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("SMS Message Body") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .testTag("simulator_body")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    sender = "bKash"
                    body = "You have received Tk 1500.0 from 01911112222. TrxID ABC123XYZ. Balance Tk 5200."
                }
            ) {
                Text("Sample bKash")
            }
            Button(
                onClick = {
                    sender = "Nagad"
                    body = "Cash In Tk 2500.0 successful. Sender: 01822223333 TrxID NGD987654."
                }
            ) {
                Text("Sample Nagad")
            }
            Button(
                onClick = {
                    sender = "01700000000"
                    body = "Bhai 500 taka pathaisi. TrxID UNK555444."
                }
            ) {
                Text("Unknown (Pending)")
            }
        }

        Button(
            onClick = {
                viewModel.simulateSms(sender, body)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("simulate_button")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simulate Receiving SMS")
        }
    }
}

@Composable
fun AdminScreen(viewModel: MainViewModel) {
    val pendingList by viewModel.pendingTransactions.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Admin Approval Panel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Transactions from unofficial numbers require manual review.", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (pendingList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No pending transactions to review.", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(pendingList) { tx ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Amount: ৳ %.2f".format(tx.amount), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("TrxID: ${tx.trxId}", fontSize = 14.sp)
                            Text("Sender Phone: ${tx.senderPhone}", fontSize = 14.sp)
                            Text("Message: ${tx.messageBody}", fontSize = 12.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.updateStatus(tx.id, "REJECTED") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                    modifier = Modifier.testTag("reject_${tx.id}")
                                ) {
                                    Text("Reject")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.updateStatus(tx.id, "VERIFIED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    modifier = Modifier.testTag("approve_${tx.id}")
                                ) {
                                    Text("Approve / Verify")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val currentUrl by viewModel.supabaseUrl.collectAsState()
    val currentKey by viewModel.supabaseKey.collectAsState()

    var urlInput by remember { mutableStateOf(currentUrl) }
    var keyInput by remember { mutableStateOf(currentKey) }
    var savedMessage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Supabase & App Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Configure your Supabase project URL and Anon Key for real-time sync.", style = MaterialTheme.typography.bodyMedium)

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("Supabase Project URL") },
            placeholder = { Text("https://your-project.supabase.co") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("supabase_url_input")
        )

        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("Supabase Anon Key") },
            placeholder = { Text("eyJhbGciOi...") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("supabase_key_input")
        )

        Button(
            onClick = {
                viewModel.saveSupabaseConfig(urlInput, keyInput)
                savedMessage = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_config_button")
        ) {
            Text("Save Supabase Configuration")
        }

        if (savedMessage) {
            Text("Configuration saved successfully!", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                viewModel.syncAllUnsynced()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Sync, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sync Unsynced Transactions Now")
        }
    }
}
