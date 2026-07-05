package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.School
import com.example.data.model.ActivationCode
import com.example.ui.viewmodel.SmartResultViewModel
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    viewModel: SmartResultViewModel,
    schools: List<School>,
    onGoBack: () -> Unit
) {
    var activeAdminTab by remember { mutableStateOf(0) } // 0 = Schools Directory, 1 = Licence Keys Generator

    var searchQuery by remember { mutableStateOf("") }
    var showAddSchoolDialog by remember { mutableStateOf(false) }

    // State for manual register school from admin
    var newSchoolName by remember { mutableStateOf("") }
    var newSchoolEmail by remember { mutableStateOf("") }
    var newSchoolPhone by remember { mutableStateOf("") }
    var newSchoolAddress by remember { mutableStateOf("") }
    var newSchoolType by remember { mutableStateOf("Both") }
    var newSchoolExpiry by remember { mutableStateOf("2027-06-06") }

    // State for generating activation code
    var durationDropdownExpanded by remember { mutableStateOf(false) }
    var selectedDurationMonths by remember { mutableStateOf(12) } // default 12 months (1 year)
    
    // State for applying/redeeming activation code manual widget
    var redeemCodeValue by remember { mutableStateOf("") }
    var selectedRedeemSchoolId by remember { mutableStateOf<Int?>(null) }
    var redeemSchoolDropdownExpanded by remember { mutableStateOf(false) }
    var redeemStatusMessage by remember { mutableStateOf("") }
    var redeemIsSuccess by remember { mutableStateOf(true) }

    // Observe Activation Codes reactively from db Flow
    val activationCodes by viewModel.allActivationCodes.collectAsState()

    // Calculated Statistics
    val totalSchoolsCount = schools.size
    val activeSchoolsCount = schools.count { it.isActive && !isExpired(it.subscriptionExpiry) }
    val suspendedOrExpiredCount = totalSchoolsCount - activeSchoolsCount

    // Local Search Filter
    val filteredSchools = schools.filter { school ->
        school.name.contains(searchQuery, ignoreCase = true) || 
        school.email.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Card(
                            modifier = Modifier.size(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_logo),
                                    contentDescription = "SmartResult Logo",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Super Admin Console",
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onGoBack,
                        modifier = Modifier.testTag("super_admin_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val context = LocalContext.current
                    var isSyncing by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = {
                            isSyncing = true
                            viewModel.syncCloud { success, msg ->
                                isSyncing = false
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("super_admin_cloud_sync_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Cloud Backend")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        },
        floatingActionButton = {
            if (activeAdminTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSchoolDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Register School") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("admin_register_school_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Stats Row inspired by Tailwind spacing grids
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminStatCard(
                    title = "Registered Schools",
                    count = "$totalSchoolsCount",
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Default.Home,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    title = "Active Licences",
                    count = "$activeSchoolsCount",
                    color = Color(0xFF10B981), // Green
                    icon = Icons.Default.Info,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    title = "Suspended / Expired",
                    count = "$suspendedOrExpiredCount",
                    color = Color(0xFFEF4444), // Red
                    icon = Icons.Default.Warning,
                    modifier = Modifier.weight(1f)
                )
            }

            // Material 3 custom Tab Row to switch workspaces
            TabRow(
                selectedTabIndex = activeAdminTab,
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = activeAdminTab == 0,
                    onClick = { activeAdminTab = 0 },
                    text = { Text("Schools Directory", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) }
                )
                Tab(
                    selected = activeAdminTab == 1,
                    onClick = { activeAdminTab = 1 },
                    text = { Text("Licence Generator", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) }
                )
            }

            if (activeAdminTab == 0) {
                // WORKSPACE 0: Schools list directory
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search and Navigation Controls section
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search schools by name or admin email...", fontSize = 14.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_school_search_bar"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            )
                        }
                    }

                    // Main Directory Grid/Row List
                    if (filteredSchools.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No School Records Match",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Try adjusting your search criteria or register a new tenant profile below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredSchools) { school ->
                                SchoolLicenceListItem(
                                    school = school,
                                    onStatusToggle = { isActive ->
                                        viewModel.updateSchoolSubscription(school.id, isActive, school.subscriptionExpiry)
                                    },
                                    onExtendSubscription = { days ->
                                        val updatedDateStr = extendExpiryDate(school.subscriptionExpiry, days)
                                        viewModel.updateSchoolSubscription(school.id, school.isActive, updatedDateStr)
                                    },
                                    onSetExpired = {
                                        viewModel.updateSchoolSubscription(school.id, school.isActive, "2024-01-01")
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // WORKSPACE 1: Activation code generator list and redeem widget!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    
                    // Alphanumeric Core Generator Form Component (Requested)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Generate Licence Activation Keys",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Generate secure, unique alphanumeric voucher codes to extend a school's valid portal instance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))

                            // Subscription Duration Selector Dropdown
                            Text(
                                text = "Select Licence Duration Plan",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            Box {
                                OutlinedCard(
                                    onClick = { durationDropdownExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("admin_duration_dropdown"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val label = when (selectedDurationMonths) {
                                            1 -> "1 Month Subscription"
                                            3 -> "3 Months (Quarterly)"
                                            6 -> "6 Months (Bi-annual)"
                                            12 -> "1 Year (Annual Licence)"
                                            else -> "$selectedDurationMonths Months Plan"
                                        }
                                        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }

                                DropdownMenu(
                                    expanded = durationDropdownExpanded,
                                    onDismissRequest = { durationDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("1 Month Access") },
                                        onClick = {
                                            selectedDurationMonths = 1
                                            durationDropdownExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("3 Months Access") },
                                        onClick = {
                                            selectedDurationMonths = 3
                                            durationDropdownExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("6 Months Access") },
                                        onClick = {
                                            selectedDurationMonths = 6
                                            durationDropdownExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("1 Year Access (Highly Recommended)") },
                                        onClick = {
                                            selectedDurationMonths = 12
                                            durationDropdownExpanded = false
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action button to produce Alphanumeric format (AAAA-BBBB-CCCC) and save
                            Button(
                                onClick = {
                                    viewModel.generateActivationCode(selectedDurationMonths)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("generate_code_confirm_button"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Alphanumeric Key", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Redemption Form / Voucher Applier Component
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Apply Voucher Licence Directly", fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = redeemCodeValue,
                                onValueChange = { redeemCodeValue = it.uppercase() },
                                label = { Text("Voucher Activation Code (AAAA-BBBB-CCCC)") },
                                placeholder = { Text("e.g. XV2G-H9K3-PLW4") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("apply_code_text_field"),
                                shape = RoundedCornerShape(8.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // School selection dropdown
                            Box {
                                OutlinedCard(
                                    onClick = { redeemSchoolDropdownExpanded = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("apply_code_school_dropdown"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val activeSchoolName = schools.find { it.id == selectedRedeemSchoolId }?.name ?: "Select Target School"
                                        Text(activeSchoolName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }

                                DropdownMenu(
                                    expanded = redeemSchoolDropdownExpanded,
                                    onDismissRequest = { redeemSchoolDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    schools.forEach { school ->
                                        DropdownMenuItem(
                                            text = { Text(school.name) },
                                            onClick = {
                                                selectedRedeemSchoolId = school.id
                                                redeemSchoolDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (redeemStatusMessage.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (redeemIsSuccess) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFEF4444).copy(alpha = 0.15f)
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = redeemStatusMessage,
                                        modifier = Modifier.padding(8.dp),
                                        color = if (redeemIsSuccess) Color(0xFF10E2A1) else Color(0xFFEF4444),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    val selSchoolId = selectedRedeemSchoolId
                                    if (selSchoolId != null && redeemCodeValue.trim().isNotEmpty()) {
                                        viewModel.redeemActivationCodeForSchool(
                                            codeStr = redeemCodeValue.trim(),
                                            schoolId = selSchoolId,
                                            onResult = { success, msg ->
                                                redeemIsSuccess = success
                                                redeemStatusMessage = msg
                                                if (success) redeemCodeValue = ""
                                            }
                                        )
                                    } else {
                                        redeemIsSuccess = false
                                        redeemStatusMessage = "Please insert voucher code and select a school first."
                                    }
                                },
                                enabled = selectedRedeemSchoolId != null && redeemCodeValue.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("apply_code_submit_button")
                            ) {
                                Text("Apply Subscription Plan", fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Key Vault Ledger List Section
                    Text(
                        text = "Voucher Ledger Registry (${activationCodes.size})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    if (activationCodes.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f)
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No keys generated yet. Click generate above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        // Display keys using nested items for simple scroll layout bounds
                        activationCodes.forEach { voucher ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voucher_ledger_item_${voucher.code}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = CardDefaults.outlinedCardBorder().copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(
                                        if (voucher.isUsed) MaterialTheme.colorScheme.outlineVariant.copy(0.3f) 
                                        else MaterialTheme.colorScheme.primary.copy(0.12f)
                                    )
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Voucher alphanumeric formatted key
                                        Text(
                                            text = voucher.code,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (voucher.isUsed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable {
                                                // Preload code into the redemption form
                                                redeemCodeValue = voucher.code
                                            }
                                        )

                                        // Status Banner Code
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (voucher.isUsed) Color(0xFF64748B).copy(alpha = 0.15f) else Color(0xFF10B981).copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = if (voucher.isUsed) "USED" else "AVAILABLE",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (voucher.isUsed) Color(0xFF94A3B8) else Color(0xFF10B981)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Plan: ${voucher.durationMonths} Months Access",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = "Gen: ${voucher.generatedAt.take(10)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }

                                    if (voucher.isUsed && voucher.usedBySchoolName.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Applied To: ${voucher.usedBySchoolName}",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // Modal Form Setup Dialog (School self registration)
        if (showAddSchoolDialog) {
            AlertDialog(
                onDismissRequest = { showAddSchoolDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Register New School")
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = newSchoolName,
                            onValueChange = { newSchoolName = it },
                            label = { Text("School Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_school_name")
                        )
                        OutlinedTextField(
                            value = newSchoolEmail,
                            onValueChange = { newSchoolEmail = it },
                            label = { Text("Admin Email Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newSchoolPhone,
                            onValueChange = { newSchoolPhone = it },
                            label = { Text("Office Telephone") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newSchoolAddress,
                            onValueChange = { newSchoolAddress = it },
                            label = { Text("Physical Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        // School Level Type selector
                        Text("System Curriculum", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Primary", "Secondary", "Both").forEach { type ->
                                val selected = newSchoolType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = { newSchoolType = type },
                                    label = { Text(type) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newSchoolExpiry,
                            onValueChange = { newSchoolExpiry = it },
                            label = { Text("Licence Expiry (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newSchoolName.trim().isNotEmpty() && newSchoolEmail.trim().isNotEmpty()) {
                                viewModel.registerNewSchoolFromAdmin(
                                    name = newSchoolName.trim(),
                                    address = newSchoolAddress.trim(),
                                    phone = newSchoolPhone.trim(),
                                    email = newSchoolEmail.trim(),
                                    schoolType = newSchoolType,
                                    logoPath = "🎓 Standard Emblem",
                                    isActive = true,
                                    subscriptionExpiry = newSchoolExpiry.trim()
                                )
                                // Clear fields & close
                                newSchoolName = ""
                                newSchoolEmail = ""
                                newSchoolPhone = ""
                                newSchoolAddress = ""
                                newSchoolExpiry = "2027-06-06"
                                showAddSchoolDialog = false
                            }
                        },
                        enabled = newSchoolName.isNotBlank() && newSchoolEmail.isNotBlank()
                    ) {
                        Text("Confirm Seed")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddSchoolDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun AdminStatCard(
    title: String,
    count: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.08f)
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(color.copy(alpha = 0.2f))
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = color
                )
            )
        }
    }
}

@Composable
fun SchoolLicenceListItem(
    school: School,
    onStatusToggle: (Boolean) -> Unit,
    onExtendSubscription: (Int) -> Unit,
    onSetExpired: () -> Unit
) {
    val isExpired = isExpired(school.subscriptionExpiry)
    val statusText = when {
        !school.isActive -> "SUSPENDED"
        isExpired -> "EXPIRED"
        else -> "ACTIVE"
    }
    
    val statusColor = when {
        !school.isActive -> Color(0xFF94A3B8) // Slate gray
        isExpired -> Color(0xFFEF4444) // Vibrant red
        else -> Color(0xFF10B981) // Vibrant green
    }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Row 1: Header / Logo & Basic Meta
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (school.name.isNotEmpty()) school.name.take(1).uppercase() else "S",
                        color = statusColor,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = school.name,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "${school.schoolType} Level • ${school.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                // Subscription Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.15f),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(statusColor.copy(alpha = 0.3f))
                    )
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = statusColor
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Row 2: Licence Status, Phone, Address details
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Office Line:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(school.phone.ifBlank { "N/A" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Address:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(school.address.ifBlank { "N/A" }, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Licence Valid Until:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text(
                        text = school.subscriptionExpiry,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpired && school.isActive) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Row 3: Admin Operation Buttons Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Suspended / Activate Account toggler
                Button(
                    onClick = { onStatusToggle(!school.isActive) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (school.isActive) Color(0xFFEF4444).copy(alpha = 0.12f) else Color(0xFF10B981).copy(alpha = 0.12f),
                        contentColor = if (school.isActive) Color(0xFFEF4444) else Color(0xFF10B981)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        imageVector = if (school.isActive) Icons.Default.Lock else Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (school.isActive) "Suspend" else "Activate", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }

                // Quick Extend Presets
                OutlinedButton(
                    onClick = { onExtendSubscription(30) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+30 Days", style = MaterialTheme.typography.bodySmall)
                }

                OutlinedButton(
                    onClick = { onExtendSubscription(365) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+1 Year", style = MaterialTheme.typography.bodySmall)
                }

                // Quick Set Expired button for status test simulation
                IconButton(
                    onClick = onSetExpired,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.08f)),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = Color(0xFFEF4444)
                    )
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Force Expire", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// Simple Date Helpers for Subscription Check
fun isExpired(dateStr: String): Boolean {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val expiryDate = sdf.parse(dateStr) ?: return false
        val currentDate = Date()
        expiryDate.before(currentDate)
    } catch (e: Exception) {
        false
    }
}

fun extendExpiryDate(dateStr: String, days: Int): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val expiryDate = sdf.parse(dateStr) ?: Date()
        val calendar = Calendar.getInstance()
        calendar.time = expiryDate
        calendar.add(Calendar.DAY_OF_YEAR, days)
        sdf.format(calendar.time)
    } catch (e: Exception) {
        // Fallback fallback: extend 1 month from today
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, days)
        sdf.format(calendar.time)
    }
}
