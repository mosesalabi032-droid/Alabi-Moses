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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.ui.viewmodel.SmartResultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentManagementScreen(
    viewModel: SmartResultViewModel,
    students: List<Student>,
    classes: List<SchoolClass>,
    onGoBack: () -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    // Add Student Popup states
    var showAddStudentPopup by remember { mutableStateOf(false) }
    var admissionNo by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var dob by remember { mutableStateOf("2016-08-15") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<Int?>(null) }
    var selectedAvatarIndex by remember { mutableStateOf(0) }

    // Edit states
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    // Class Filter
    var activeClassFilter by remember { mutableStateOf<Int?>(null) }

    val filteredList = if (activeClassFilter == null) {
        searchResults
    } else {
        searchResults.filter { it.classId == activeClassFilter }
    }

    val avatars = listOf("🧑‍🎓 Scholar Boy", "👩‍🎓 Scholar Girl", "🎒 School Nerd", "🌟 Star Leader", "🧪 Scientist Kid")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Student Directory Directory", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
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
                modifier = Modifier.testTag("students_appbar")
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (classes.isNotEmpty()) {
                        selectedClassId = classes.first().id
                        showAddStudentPopup = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Person, contentDescription = "Enroll Student")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search Input Block
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(0.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        label = { Text("Find by Student Name or Registration Badge") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("student_search_input")
                    )

                    // Horizontal filter pills by class
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Filter class:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        InputChip(
                            selected = activeClassFilter == null,
                            onClick = { activeClassFilter = null },
                            label = { Text("All Classes") }
                        )
                        classes.take(4).forEach { schoolClass ->
                            InputChip(
                                selected = activeClassFilter == schoolClass.id,
                                onClick = { activeClassFilter = schoolClass.id },
                                label = { Text(schoolClass.name) }
                            )
                        }
                    }
                }
            }

            // Student Directory directory
            if (filteredList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No Students Registered", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Click the FAB button at bottom-right to insert student data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredList, key = { it.admissionNumber }) { student ->
                        val crsClass = classes.find { it.id == student.classId }
                        val className = crsClass?.name ?: "Unknown Class"

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (student.passportPhoto.isNotEmpty()) {
                                                student.passportPhoto.take(2)
                                            } else "🎓",
                                            fontSize = 26.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(student.fullName, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                        Text(
                                            "Class: $className | Reg No: ${student.admissionNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                        Text(
                                            "Parent: ${student.parentName} (${student.parentPhone})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                    }
                                }

                                Row {
                                    IconButton(onClick = { editingStudent = student }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { viewModel.deleteStudent(student) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Expel Student", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Insert Student Dialog
    if (showAddStudentPopup) {
        AlertDialog(
            onDismissRequest = { showAddStudentPopup = false },
            title = { Text("Enroll Student Into Records", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = admissionNo,
                        onValueChange = { admissionNo = it },
                        label = { Text("Admission Number (Must be unique)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_admission_num")
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Student Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_fullname")
                    )

                    // Gender Selector
                    var genderExp by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = genderExp,
                        onExpandedChange = { genderExp = it }
                    ) {
                        OutlinedTextField(
                            value = gender,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gender / Sex") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = genderExp, onDismissRequest = { genderExp = false }) {
                            DropdownMenuItem(text = { Text("Male") }, onClick = { gender = "Male"; genderExp = false })
                            DropdownMenuItem(text = { Text("Female") }, onClick = { gender = "Female"; genderExp = false })
                            DropdownMenuItem(text = { Text("Other") }, onClick = { gender = "Other"; genderExp = false })
                        }
                    }

                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("Date of Birth (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Class Dropdown Selection
                    var classExp by remember { mutableStateOf(false) }
                    val currentSelectionText = classes.find { it.id == selectedClassId }?.name ?: "Select Class"
                    ExposedDropdownMenuBox(
                        expanded = classExp,
                        onExpandedChange = { classExp = it }
                    ) {
                        OutlinedTextField(
                            value = currentSelectionText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Class Grade") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = classExp, onDismissRequest = { classExp = false }) {
                            classes.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.name) },
                                    onClick = {
                                        selectedClassId = schoolClass.id
                                        classExp = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = parentName,
                        onValueChange = { parentName = it },
                        label = { Text("Parent/Guardian Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = parentPhone,
                        onValueChange = { parentPhone = it },
                        label = { Text("Parent Mobile Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Avatar badge choice
                    Text("Select Avatar Badge:", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        avatars.forEachIndexed { idx, av ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedAvatarIndex == idx) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .clickable { selectedAvatarIndex = idx }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(av.take(2), fontSize = 24.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalClassId = selectedClassId
                        if (admissionNo.trim().isNotEmpty() && fullName.trim().isNotEmpty() && finalClassId != null) {
                            viewModel.addStudent(
                                admissionNumber = admissionNo.trim(),
                                fullName = fullName.trim(),
                                gender = gender,
                                dateOfBirth = dob,
                                classId = finalClassId,
                                parentName = parentName.trim(),
                                parentPhone = parentPhone.trim(),
                                passportPhoto = avatars[selectedAvatarIndex]
                            )
                            // Reset states
                            admissionNo = ""
                            fullName = ""
                            parentName = ""
                            parentPhone = ""
                            showAddStudentPopup = false
                        }
                    },
                    modifier = Modifier.testTag("submit_student_form")
                ) {
                    Text("Enroll Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStudentPopup = false }) { Text("Cancel") }
            }
        )
    }

    // Editing Student Profile Popup
    editingStudent?.let { original ->
        var editName by remember { mutableStateOf(original.fullName) }
        var editParentName by remember { mutableStateOf(original.parentName) }
        var editParentPhone by remember { mutableStateOf(original.parentPhone) }
        var editDob by remember { mutableStateOf(original.dateOfBirth) }
        var editClassId by remember { mutableStateOf(original.classId) }

        AlertDialog(
            onDismissRequest = { editingStudent = null },
            title = { Text("Modify Student Credentials") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Student Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editDob,
                        onValueChange = { editDob = it },
                        label = { Text("Date of Birth") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editParentName,
                        onValueChange = { editParentName = it },
                        label = { Text("Parent/Guardian Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editParentPhone,
                        onValueChange = { editParentPhone = it },
                        label = { Text("Parent Mobile") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    var clExp by remember { mutableStateOf(false) }
                    val crsClassText = classes.find { it.id == editClassId }?.name ?: "Select Class"
                    ExposedDropdownMenuBox(
                        expanded = clExp,
                        onExpandedChange = { clExp = it }
                    ) {
                        OutlinedTextField(
                            value = crsClassText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("School Class") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = clExp, onDismissRequest = { clExp = false }) {
                            classes.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.name) },
                                    onClick = {
                                        editClassId = schoolClass.id
                                        clExp = false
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
                        if (editName.trim().isNotEmpty()) {
                            viewModel.editStudent(
                                original.copy(
                                    fullName = editName.trim(),
                                    dateOfBirth = editDob,
                                    parentName = editParentName.trim(),
                                    parentPhone = editParentPhone.trim(),
                                    classId = editClassId
                                )
                            )
                            editingStudent = null
                        }
                    }
                ) {
                    Text("Confirm Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingStudent = null }) { Text("Cancel") }
            }
        )
    }
}
