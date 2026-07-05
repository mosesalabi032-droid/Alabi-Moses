package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SchoolClass
import com.example.data.model.Subject
import com.example.ui.viewmodel.SmartResultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicSetupScreen(
    viewModel: SmartResultViewModel,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    defaultTab: Int = 0, // 0 = Classes, 1 = Subjects
    onGoBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(defaultTab) }
    
    // Add Class Modal State
    var showAddClass by remember { mutableStateOf(false) }
    var classInputName by remember { mutableStateOf("") }
    var classInputLevelType by remember { mutableStateOf("Primary") } // or Secondary

    // Add Subject Modal State
    var showAddSubject by remember { mutableStateOf(false) }
    var subjectInputName by remember { mutableStateOf("") }
    var subjectInputLevelType by remember { mutableStateOf("Primary") }

    // Edit states
    var editingClass by remember { mutableStateOf<SchoolClass?>(null) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Academic Structuring Setup", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Return")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("academic_setup_appbar")
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        showAddClass = true
                    } else {
                        showAddSubject = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = if (selectedTab == 0) "Create Class" else "Create Subject")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Screen Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Classes (${classes.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Subjects (${subjects.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Screen Tab Content
            if (selectedTab == 0) {
                // Classes Directory List
                if (classes.isEmpty()) {
                    AcademicEmptyState("No Classes Found", "Tap the + button to establish a primary or secondary grade level.", Icons.Default.Home)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(classes) { schoolClass ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Home,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(schoolClass.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                            Text(
                                                "Category: ${schoolClass.schoolType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = { editingClass = schoolClass }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Class Name", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { viewModel.deleteClass(schoolClass) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Class Status", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Subjects Directory List
                if (subjects.isEmpty()) {
                    AcademicEmptyState("No Subjects Configured", "Tap + button to establish a manual academic course unit entry.", Icons.Default.List)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(subjects) { subject ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.List,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(subject.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                            Text(
                                                "Target Level: ${subject.schoolType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(onClick = { editingSubject = subject }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Subject Type", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { viewModel.deleteSubject(subject) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Subject Type", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal adding manual classes
    if (showAddClass) {
        AlertDialog(
            onDismissRequest = { showAddClass = false },
            title = { Text("Establish Class Setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = classInputName,
                        onValueChange = { classInputName = it },
                        label = { Text("Class Name (e.g. Primary 1, JSS2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    var typeDropdownExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = typeDropdownExpanded,
                        onExpandedChange = { typeDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = classInputLevelType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Class Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = typeDropdownExpanded,
                            onDismissRequest = { typeDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("Primary Level") }, onClick = { classInputLevelType = "Primary"; typeDropdownExpanded = false })
                            DropdownMenuItem(text = { Text("Secondary Level") }, onClick = { classInputLevelType = "Secondary"; typeDropdownExpanded = false })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (classInputName.trim().isNotEmpty()) {
                            viewModel.addClass(classInputName, classInputLevelType)
                            classInputName = ""
                            showAddClass = false
                        }
                    }
                ) {
                    Text("Save Class")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddClass = false }) { Text("Cancel") }
            }
        )
    }

    // Modal adding manual subjects
    if (showAddSubject) {
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Load Standard Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = subjectInputName,
                        onValueChange = { subjectInputName = it },
                        label = { Text("Subject Name (e.g. Mathematics)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    var typeDropdownExp by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = typeDropdownExp,
                        onExpandedChange = { typeDropdownExp = it }
                    ) {
                        OutlinedTextField(
                            value = subjectInputLevelType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Curriculum Suitability") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeDropdownExp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = typeDropdownExp,
                            onDismissRequest = { typeDropdownExp = false }
                        ) {
                            DropdownMenuItem(text = { Text("Primary School") }, onClick = { subjectInputLevelType = "Primary"; typeDropdownExp = false })
                            DropdownMenuItem(text = { Text("Secondary School") }, onClick = { subjectInputLevelType = "Secondary"; typeDropdownExp = false })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subjectInputName.trim().isNotEmpty()) {
                            viewModel.addSubject(subjectInputName, subjectInputLevelType)
                            subjectInputName = ""
                            showAddSubject = false
                        }
                    }
                ) {
                    Text("Save Subject")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubject = false }) { Text("Cancel") }
            }
        )
    }

    // Editing modal Class name
    editingClass?.let { original ->
        var editName by remember { mutableStateOf(original.name) }
        AlertDialog(
            onDismissRequest = { editingClass = null },
            title = { Text("Modify Class Credentials") },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Class Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.trim().isNotEmpty()) {
                            viewModel.editClass(original.copy(name = editName))
                            editingClass = null
                        }
                    }
                ) {
                    Text("Confirm Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingClass = null }) { Text("Cancel") }
            }
        )
    }

    // Editing modal Subject name
    editingSubject?.let { original ->
        var editName by remember { mutableStateOf(original.name) }
        AlertDialog(
            onDismissRequest = { editingSubject = null },
            title = { Text("Modify Subject Details") },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Course Unit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.trim().isNotEmpty()) {
                            viewModel.editSubject(original.copy(name = editName))
                            editingSubject = null
                        }
                    }
                ) {
                    Text("Confirm Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSubject = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AcademicEmptyState(
    heading: String,
    tip: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(heading, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            tip,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
    }
}
