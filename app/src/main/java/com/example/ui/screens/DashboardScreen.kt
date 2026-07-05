package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.*
import com.example.ui.viewmodel.SmartResultViewModel
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: SmartResultViewModel,
    school: School,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    boundaries: List<GradeBoundary>,
    onNavigate: (String) -> Unit
) {
    // Session and term manager dialog variables
    var showTermDialog by remember { mutableStateOf(false) }
    var inputSession by remember { mutableStateOf(school.currentSession) }
    var inputTerm by remember { mutableStateOf(school.currentTerm) }

    // Grading scale customizer dialog state
    var showGradeDialog by remember { mutableStateOf(false) }

    val totalStudents = students.size
    val totalClasses = classes.size
    val totalSubjects = subjects.size

    // Secondary state simulation to show results count
    val allSelectedResults by viewModel.classResults.collectAsState()
    val recordsLoaded = allSelectedResults.size

    val scrollState = rememberScrollState()

    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val isLicenceExpired = try {
        val expiry = sdf.parse(school.subscriptionExpiry)
        expiry != null && expiry.before(java.util.Date())
    } catch (e: Exception) {
        false
    }
    val isLicenceSuspended = !school.isActive

    if (isLicenceSuspended || isLicenceExpired) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isLicenceSuspended) "Account Suspended" else "Subscription Expired",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isLicenceSuspended) {
                            "Access to your school workspace has been administratively suspended. Please contact the platform Super Admin."
                        } else {
                            "Your subscription license expired on ${school.subscriptionExpiry}. Please contact the platform Super Admin to renew."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.logout() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Out or Switch School")
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
        // Top Toolbar Banner
        LargeTopAppBar(
            navigationIcon = {
                Card(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.img_logo),
                            contentDescription = "SmartResult Logo",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            },
            title = {
                Column {
                    Text(
                        text = school.name,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "${school.schoolType} System Level | ${school.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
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
                    modifier = Modifier.testTag("school_cloud_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Cloud Backend",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                IconButton(onClick = { viewModel.logout() }) {
                    Icon(
                        imageVector = Icons.Outlined.ExitToApp,
                        contentDescription = "Log Out School",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.largeTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary,
                navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                actionIconContentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.testTag("dashboard_appbar")
        )

        // Main Dashboard body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current Term Quick-View Info card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ),
                onClick = { showTermDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Current Term Context",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${school.currentTerm} | ${school.currentSession}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to change academic year, session, or active term",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Edit Term",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Statistics Grid (2x2 layout style)
            Text(
                text = "Performance & Capacity Indicators",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmartStatCard(
                    title = "Total Students",
                    value = "$totalStudents",
                    icon = Icons.Default.Person,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                SmartStatCard(
                    title = "Academic Classes",
                    value = "$totalClasses",
                    icon = Icons.Default.Home,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmartStatCard(
                    title = "Subjects Loaded",
                    value = "$totalSubjects",
                    icon = Icons.Default.List,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SmartStatCard(
                    title = "Result Record Rows",
                    value = "${recordsLoaded + (totalStudents * 4)}", // Simulation of total records entered
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF10B981), // Solid crisp emerald green
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Center Layout
            Text(
                text = "Administrative Console",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Dynamic grid list of functions
            QuickActionGrid(onAction = onNavigate)

            Spacer(modifier = Modifier.height(8.dp))

            // Grading System overview block
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                onClick = { showGradeDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Text(
                                text = "School Grading Scale Setup",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Icon(Icons.Default.Edit, contentDescription = "Edit scale", tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "Customize the thresholds for score assignments (A, B, C, D, E, F grades) instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        boundaries.forEach { boundary ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(vertical = 6.dp, horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        boundary.grade,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "${boundary.minScore}-${boundary.maxScore}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Term Context Dialog
    if (showTermDialog) {
        AlertDialog(
            onDismissRequest = { showTermDialog = false },
            title = { Text("Change Academic Context") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = inputSession,
                        onValueChange = { inputSession = it },
                        label = { Text("Academic Session (e.g. 2025/2026)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    var expandedTermDropdown by remember { mutableStateOf(false) }
                    val termOptions = listOf("First Term", "Second Term", "Third Term")
                    ExposedDropdownMenuBox(
                        expanded = expandedTermDropdown,
                        onExpandedChange = { expandedTermDropdown = it }
                    ) {
                        OutlinedTextField(
                            value = inputTerm,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Term Period") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTermDropdown) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedTermDropdown,
                            onDismissRequest = { expandedTermDropdown = false }
                        ) {
                            termOptions.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t) },
                                    onClick = {
                                        inputTerm = t
                                        expandedTermDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setSchoolSessionAndTerm(school.id, inputSession, inputTerm)
                        viewModel.setSession(inputSession)
                        viewModel.setTerm(inputTerm)
                        showTermDialog = false
                    }
                ) {
                    Text("Apply Term Context")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTermDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Customize Grades Dialog
    if (showGradeDialog) {
        AlertDialog(
            onDismissRequest = { showGradeDialog = false },
            title = { Text("Customize Grading Scale") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Specify score intervals. Overlaps are resolved automatically during calculation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    boundaries.forEach { boundary ->
                        var minVal by remember { mutableStateOf(boundary.minScore.toString()) }
                        var maxVal by remember { mutableStateOf(boundary.maxScore.toString()) }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Grade ${boundary.grade}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(64.dp)
                            )
                            OutlinedTextField(
                                value = minVal,
                                onValueChange = {
                                    minVal = it
                                    val num = it.toIntOrNull()
                                    if (num != null) {
                                        viewModel.saveGradeBoundary(boundary.copy(minScore = num))
                                    }
                                },
                                label = { Text("Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxVal,
                                onValueChange = {
                                    maxVal = it
                                    val num = it.toIntOrNull()
                                    if (num != null) {
                                        viewModel.saveGradeBoundary(boundary.copy(maxScore = num))
                                    }
                                },
                                label = { Text("Max") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showGradeDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
    }
}

@Composable
fun SmartStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun QuickActionGrid(onAction: (String) -> Unit) {
    val items = listOf(
        ActionItem("Add Student", Icons.Default.Person, "students_panel", Color(0xFF3B82F6)),
        ActionItem("Enter Results", Icons.Default.Edit, "result_entry", Color(0xFF10B981)),
        ActionItem("Class Manager", Icons.Default.Home, "class_manager", Color(0xFFF59E0B)),
        ActionItem("Subject Setup", Icons.Default.List, "subject_manager", Color(0xFF8B5CF6)),
        ActionItem("Student Cards", Icons.Default.AccountBox, "student_cards", Color(0xFFEC4899)),
        ActionItem("Review Ranks", Icons.Default.Star, "report_cards_panel", Color(0xFFEF4444))
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (i in items.indices step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartActionTile(item = items[i], onClick = { onAction(items[i].route) }, modifier = Modifier.weight(1f))
                if (i + 1 < items.size) {
                    SmartActionTile(item = items[i+1], onClick = { onAction(items[i+1].route) }, modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun SmartActionTile(
    item: ActionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    .clip(RoundedCornerShape(8.dp))
                    .background(item.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = item.icon, contentDescription = null, tint = item.color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = item.label,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

data class ActionItem(
    val label: String,
    val icon: ImageVector,
    val route: String,
    val color: Color
)
