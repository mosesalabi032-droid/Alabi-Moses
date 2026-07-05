package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.*
import com.example.ui.viewmodel.SmartResultViewModel
import com.example.ui.viewmodel.StudentCumulativeScore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDashboardScreen(
    viewModel: SmartResultViewModel,
    school: School,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    boundaries: List<GradeBoundary>,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    
    val teacherAccount by viewModel.currentUserAccount.collectAsState()
    val initialAssignedClassId by viewModel.teacherClassId.collectAsState()
    
    // Scoped class selection
    var selectedClassId by remember { mutableStateOf<Int?>(null) }
    var classDropdownExpanded by remember { mutableStateOf(false) }

    // Navigation Tab state: 0 = Students, 1 = Results, 2 = Subjects, 3 = Rankings
    var activeTab by remember { mutableStateOf(0) }

    // Sync selected class with teacher preferences
    LaunchedEffect(classes, initialAssignedClassId) {
        if (selectedClassId == null) {
            selectedClassId = initialAssignedClassId ?: classes.firstOrNull()?.id
        }
    }

    // Ensure the ViewModel is aware of the current active class, session, and term
    LaunchedEffect(selectedClassId, school.currentSession, school.currentTerm) {
        viewModel.selectClass(selectedClassId)
        viewModel.setSession(school.currentSession)
        viewModel.setTerm(school.currentTerm)
    }

    val activeClass = classes.find { it.id == selectedClassId }
    val classStudents = students.filter { it.classId == selectedClassId }
    val classSubjects = subjects.filter { sub ->
        activeClass != null && sub.schoolType == activeClass.schoolType
    }

    val rankingsFlow = remember(selectedClassId, school.currentSession, school.currentTerm) {
        if (selectedClassId != null) {
            viewModel.calculateClassRankings(selectedClassId!!, school.currentSession, school.currentTerm)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }
    val cumulativeScores by rankingsFlow.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Card(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.img_logo),
                                contentDescription = "SmartResult Logo",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = school.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { classDropdownExpanded = true }
                        ) {
                            Text(
                                text = "Active Class: ${activeClass?.name ?: "Select Class"}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.testTag("teacher_logout_btn")
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("teacher_dashboard_bar")
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("teacher_bottom_nav")
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Students") },
                    label = { Text("Students") },
                    modifier = Modifier.testTag("teacher_nav_students")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Results") },
                    label = { Text("Enter Marks") },
                    modifier = Modifier.testTag("teacher_nav_marks")
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Subjects") },
                    label = { Text("Subjects") },
                    modifier = Modifier.testTag("teacher_nav_subjects")
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Rankings") },
                    label = { Text("Ranks") },
                    modifier = Modifier.testTag("teacher_nav_ranks")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Dropdown Menu class selector
            DropdownMenu(
                expanded = classDropdownExpanded,
                onDismissRequest = { classDropdownExpanded = false }
            ) {
                classes.forEach { schoolClass ->
                    DropdownMenuItem(
                        text = { Text(schoolClass.name) },
                        onClick = {
                            selectedClassId = schoolClass.id
                            classDropdownExpanded = false
                            Toast.makeText(context, "Switched class filter to: ${schoolClass.name}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            if (selectedClassId == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Locating assigned class credentials...")
                    }
                }
            } else {
                when (activeTab) {
                    0 -> TeacherStudentsTab(viewModel = viewModel, school = school, activeClass = activeClass, classStudents = classStudents, classSubjects = classSubjects, cumulativeScores = cumulativeScores)
                    1 -> TeacherResultEntryTab(viewModel = viewModel, school = school, activeClass = activeClass!!, classStudents = classStudents, classSubjects = classSubjects, allSubjects = subjects, boundaries = boundaries, cumulativeScores = cumulativeScores)
                    2 -> TeacherSubjectSetupTab(viewModel = viewModel, school = school, activeClass = activeClass, classSubjects = classSubjects)
                    3 -> TeacherRankingsTab(viewModel = viewModel, school = school, activeClass = activeClass, classStudents = classStudents, classSubjects = classSubjects, cumulativeScores = cumulativeScores)
                }
            }
        }
    }
}

// ==================== STUDENTS TAB ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherStudentsTab(
    viewModel: SmartResultViewModel,
    school: School,
    activeClass: SchoolClass?,
    classStudents: List<Student>,
    classSubjects: List<Subject>,
    cumulativeScores: List<StudentCumulativeScore>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }
    var admissionNo by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var dob by remember { mutableStateOf("2106-08-15") } // Default date matching templates
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var selectedAvatarIndex by remember { mutableStateOf(0) }

    val avatars = listOf("🧑‍🎓 Scholar Boy", "👩‍🎓 Scholar Girl", "🎒 School Nerd", "🌟 Star Leader", "🧪 Scientist Kid")

    Box(modifier = Modifier.fillMaxSize()) {
        if (classStudents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No Students Enrolled", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                    Text("Enroll pupils in your assigned class using the ADD STUDENT button below.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Student")
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Enrolled Students (${classStudents.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(classStudents) { student ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = student.passportPhoto.take(2).ifEmpty { "🧑‍🎓" },
                                        fontSize = 22.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                    Text("Reg: ${student.admissionNumber} | Sex: ${student.gender}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Guardian: ${student.parentName} (${student.parentPhone})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val results = viewModel.getAllResultsForStudent(student.admissionNumber, school.id).first()
                                            val filteredResults = results.filter {
                                                it.session == school.currentSession && it.term == school.currentTerm &&
                                                classSubjects.any { sub -> sub.id == it.subjectId }
                                            }
                                            if (filteredResults.isEmpty()) {
                                                Toast.makeText(context, "No scores entered yet for this student to generate PDF report card.", Toast.LENGTH_LONG).show()
                                                return@launch
                                            }

                                            if (activeClass == null) {
                                                Toast.makeText(context, "Error: Active class not selected", Toast.LENGTH_SHORT).show()
                                                return@launch
                                            }

                                            val pdfFile = viewModel.downloadReportCard(
                                                context = context,
                                                student = student,
                                                schoolClass = activeClass,
                                                results = filteredResults,
                                                subjects = classSubjects,
                                                cumulativeScores = cumulativeScores
                                            )

                                            if (pdfFile != null) {
                                                shareReportPdf(context, pdfFile)
                                                Toast.makeText(context, "Report card generated successfully: ${pdfFile.name}", Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(context, "Error printing pdf report card", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("teacher_download_student_pdf_${student.admissionNumber}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Download Report PDF",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteStudent(student) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Expel Student", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }

            // Placed inside outer Box for perfect alignment scope
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .testTag("teacher_add_student_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Student")
            }
        }

        // Add Student Dialog
        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Enroll Class Scholar", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = admissionNo,
                            onValueChange = { admissionNo = it },
                            label = { Text("Admission Roll Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("teacher_add_adm_no")
                        )
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("teacher_add_fullname")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { gender = "Male" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gender == "Male") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text("Male") }
                            Button(
                                onClick = { gender = "Female" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gender == "Female") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text("Female") }
                        }
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { dob = it },
                            label = { Text("Date of Birth (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = parentName,
                            onValueChange = { parentName = it },
                            label = { Text("Parent/Guardian Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = parentPhone,
                            onValueChange = { parentPhone = it },
                            label = { Text("Parent Mobile Phone") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Select Card Avatar Icon:")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            avatars.forEachIndexed { i, av ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selectedAvatarIndex == i) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { selectedAvatarIndex = i }
                                        .padding(8.dp)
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
                            if (admissionNo.trim().isEmpty() || fullName.trim().isEmpty()) {
                                Toast.makeText(context, "Admission number and Name details are mandatory", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.addStudent(
                                admissionNumber = admissionNo.trim(),
                                fullName = fullName.trim(),
                                gender = gender,
                                dateOfBirth = dob,
                                classId = activeClass?.id ?: 0,
                                parentName = parentName.trim(),
                                parentPhone = parentPhone.trim(),
                                passportPhoto = avatars[selectedAvatarIndex]
                            )
                            admissionNo = ""
                            fullName = ""
                            parentName = ""
                            parentPhone = ""
                            showAddDialog = false
                            Toast.makeText(context, "Scholar registered successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("teacher_student_submit")
                    ) {
                        Text("Save Student")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

// ==================== ENTER MARKS TAB ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherResultEntryTab(
    viewModel: SmartResultViewModel,
    school: School,
    activeClass: SchoolClass,
    classStudents: List<Student>,
    classSubjects: List<Subject>,
    allSubjects: List<Subject>,
    boundaries: List<GradeBoundary>,
    cumulativeScores: List<StudentCumulativeScore>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val classResults by viewModel.classResults.collectAsState()

    var selectedStudent by remember { mutableStateOf<Student?>(null) }
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    
    var testScoreStr by remember { mutableStateOf("") }
    var examScoreStr by remember { mutableStateOf("") }
    
    var teacherRemark by remember { mutableStateOf("") }
    var principalRemark by remember { mutableStateOf("") }

    LaunchedEffect(classStudents) {
        if (selectedStudent == null || !classStudents.contains(selectedStudent)) {
            selectedStudent = classStudents.firstOrNull()
        }
    }
    LaunchedEffect(classSubjects) {
        if (selectedSubject == null || !classSubjects.contains(selectedSubject)) {
            selectedSubject = classSubjects.firstOrNull()
        }
    }

    // Sync input fields when selected student or subject changes
    LaunchedEffect(selectedStudent, selectedSubject, classResults) {
        val matching = classResults.find {
            it.admissionNumber == selectedStudent?.admissionNumber &&
            it.subjectId == selectedSubject?.id
        }
        if (matching != null) {
            testScoreStr = matching.testScore.toString()
            examScoreStr = matching.examScore.toString()
            teacherRemark = matching.teacherRemark
            principalRemark = matching.principalRemark
        } else {
            testScoreStr = ""
            examScoreStr = ""
            teacherRemark = ""
            principalRemark = ""
        }
    }

    if (classStudents.isEmpty() || classSubjects.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Pre-requisites Missing", fontWeight = FontWeight.Bold)
                Text(
                    "You need both enrolled pupils and registered subjects loaded under this system level to begin entering results.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Secure Student Marks Registry",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary
            )

            // 1. Select Pupil Dropdown
            var stuDropExp by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = stuDropExp,
                onExpandedChange = { stuDropExp = it }
            ) {
                OutlinedTextField(
                    value = selectedStudent?.fullName ?: "Select Student",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select Student") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stuDropExp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("teacher_mark_student_select")
                )
                ExposedDropdownMenu(expanded = stuDropExp, onDismissRequest = { stuDropExp = false }) {
                    classStudents.forEach { student ->
                        DropdownMenuItem(
                            text = { Text(student.fullName) },
                            onClick = {
                                selectedStudent = student
                                stuDropExp = false
                            }
                        )
                    }
                }
            }

            // 2. Select Subject Dropdown
            var subDropExp by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = subDropExp,
                onExpandedChange = { subDropExp = it }
            ) {
                OutlinedTextField(
                    value = selectedSubject?.name ?: "Select Subject",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Select Subject") },
                    leadingIcon = { Icon(Icons.Default.List, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subDropExp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("teacher_mark_subject_select")
                )
                ExposedDropdownMenu(expanded = subDropExp, onDismissRequest = { subDropExp = false }) {
                    classSubjects.forEach { sub ->
                        DropdownMenuItem(
                            text = { Text(sub.name) },
                            onClick = {
                                selectedSubject = sub
                                subDropExp = false
                            }
                        )
                    }
                }
            }

            // 3. Mark Inputs Card
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Score Sheets (Auto-Total calculated live)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = testScoreStr,
                            onValueChange = { testScoreStr = it },
                            label = { Text("Test (Max 40)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_mark_test_input")
                        )
                        OutlinedTextField(
                            value = examScoreStr,
                            onValueChange = { examScoreStr = it },
                            label = { Text("Exam (Max 60)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_mark_exam_input")
                        )
                    }

                    val calculatedTotal = (testScoreStr.toFloatOrNull() ?: 0f) + (examScoreStr.toFloatOrNull() ?: 0f)
                    Text(
                        text = "Auto-Calculated Total Sum: $calculatedTotal points",
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    OutlinedTextField(
                        value = teacherRemark,
                        onValueChange = { teacherRemark = it },
                        label = { Text("Teacher's Custom comment") },
                        modifier = Modifier.fillMaxWidth().testTag("teacher_custom_remark_input")
                    )

                    OutlinedTextField(
                        value = principalRemark,
                        onValueChange = { principalRemark = it },
                        label = { Text("Head teacher / Admin comment") },
                        modifier = Modifier.fillMaxWidth().testTag("teacher_principal_remark_input")
                    )

                    Button(
                        onClick = {
                            val studentFinal = selectedStudent
                            val subjectFinal = selectedSubject
                            if (studentFinal != null && subjectFinal != null) {
                                val testVal = testScoreStr.toFloatOrNull() ?: 0f
                                val examVal = examScoreStr.toFloatOrNull() ?: 0f
                                
                                if (testVal < 0 || testVal > 40) {
                                    Toast.makeText(context, "Test score must be between 0 and 40", Toast.LENGTH_LONG).show()
                                    return@Button
                                }
                                if (examVal < 0 || examVal > 60) {
                                    Toast.makeText(context, "Exam score must be between 0 and 60", Toast.LENGTH_LONG).show()
                                    return@Button
                                }

                                viewModel.saveResultRecord(
                                    admissionNumber = studentFinal.admissionNumber,
                                    classId = activeClass.id,
                                    subjectId = subjectFinal.id,
                                    session = school.currentSession,
                                    term = school.currentTerm,
                                    testScore = testVal,
                                    examScore = examVal,
                                    teacherRemark = teacherRemark,
                                    principalRemark = principalRemark
                                )
                                Toast.makeText(context, "Mark recorded successfully!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("teacher_save_marks_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Record Marks & Comments", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Pupil's Full Result Preview & Error Verification Card
            Spacer(modifier = Modifier.height(8.dp))
            
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("pupil_full_results_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pupil's Full Result Preview",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Verify current scores of ${selectedStudent?.fullName ?: "selected scholar"} before committing results:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Review Info",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                    val pupilResults = classResults.filter { 
                        it.admissionNumber == selectedStudent?.admissionNumber && 
                        classSubjects.any { sub -> sub.id == it.subjectId } 
                    }

                    if (pupilResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No score sheets registered yet for this scholar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Quick Stats
                        val totalSubjects = pupilResults.size
                        val totalSum = pupilResults.sumOf { (it.testScore + it.examScore).toDouble() }.toFloat()
                        val average = totalSum / totalSubjects

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text("Subjects Count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$totalSubjects", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text("Cumulative Sum", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${"%.1f".format(totalSum)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text("Average %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${"%.2f".format(average)}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                scope.launch {
                                    val currentStudent = selectedStudent ?: return@launch
                                    val results = viewModel.getAllResultsForStudent(currentStudent.admissionNumber, school.id).first()
                                    val filteredResults = results.filter {
                                        it.session == school.currentSession && it.term == school.currentTerm &&
                                        classSubjects.any { sub -> sub.id == it.subjectId }
                                    }
                                    if (filteredResults.isEmpty()) {
                                        Toast.makeText(context, "No scores entered yet for this student to generate PDF report card.", Toast.LENGTH_LONG).show()
                                        return@launch
                                    }

                                    val pdfFile = viewModel.downloadReportCard(
                                        context = context,
                                        student = currentStudent,
                                        schoolClass = activeClass,
                                        results = filteredResults,
                                        subjects = classSubjects,
                                        cumulativeScores = cumulativeScores
                                    )

                                    if (pdfFile != null) {
                                        shareReportPdf(context, pdfFile)
                                        Toast.makeText(context, "Report card generated successfully: ${pdfFile.name}", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Error printing pdf report card", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("teacher_preview_download_pdf"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share / Download Report Card PDF", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Recorded Subject Marks & Verification:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Table Headers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Subject",
                                modifier = Modifier.weight(2f),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Test(40)",
                                modifier = Modifier.width(54.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Exam(60)",
                                modifier = Modifier.width(54.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Total",
                                modifier = Modifier.width(50.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Grade",
                                modifier = Modifier.width(44.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.width(36.dp)) 
                        }

                        // Table Rows
                        pupilResults.forEach { record ->
                            val subj = classSubjects.find { it.id == record.subjectId }
                            val subjName = subj?.name ?: "Unknown Subject"
                            val totalScore = record.testScore + record.examScore

                            var grade = "F"
                            for (boundary in boundaries) {
                                if (totalScore >= boundary.minScore && totalScore <= boundary.maxScore) {
                                    grade = boundary.grade
                                    break
                                }
                            }

                            val gradeColor = when (grade) {
                                "A", "B" -> Color(0xFF4CAF50) 
                                "C", "D" -> Color(0xFFFF9800) 
                                else -> Color(0xFFF44336) 
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (subj != null) {
                                            selectedSubject = subj
                                            Toast.makeText(context, "Loaded $subjName for correction!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = subjName,
                                    modifier = Modifier.weight(2f),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${record.testScore.toInt()}",
                                    modifier = Modifier.width(54.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${record.examScore.toInt()}",
                                    modifier = Modifier.width(54.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${totalScore.toInt()}",
                                    modifier = Modifier.width(50.dp),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = grade,
                                    modifier = Modifier.width(44.dp),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    textAlign = TextAlign.Center,
                                    color = gradeColor
                                )
                                Box(
                                    modifier = Modifier.width(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (subj != null) {
                                                selectedSubject = subj
                                                Toast.makeText(context, "Loaded $subjName for correction!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Subject $subjName",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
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
}

// ==================== SUBJECTS TAB ====================
@Composable
fun TeacherSubjectSetupTab(
    viewModel: SmartResultViewModel,
    school: School,
    activeClass: SchoolClass?,
    classSubjects: List<Subject>
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var subjectName by remember { mutableStateOf("") }

    if (activeClass == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Wait context is missing standard class selection")
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Subjects Setup for ${activeClass.schoolType} level",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                if (classSubjects.isEmpty()) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Registered Subjects", style = MaterialTheme.typography.titleMedium)
                            Text("Establish classes and subjects setup schema below.", textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(classSubjects) { subject ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("📚", fontSize = 18.sp)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(subject.name, fontWeight = FontWeight.Bold)
                                            Text("Type: ${subject.schoolType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteSubject(subject) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Subject", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("teacher_add_subject_launcher"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add New Subject", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showAddDialog) {
                AlertDialog(
                    onDismissRequest = { showAddDialog = false },
                    title = { Text("Register New Subject", fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = subjectName,
                            onValueChange = { subjectName = it },
                            label = { Text("Subject Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("teacher_add_sub_name")
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (subjectName.trim().isEmpty()) {
                                    Toast.makeText(context, "Subject name cannot be empty", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addSubject(
                                    name = subjectName.trim(),
                                    schoolType = activeClass.schoolType
                                )
                                subjectName = ""
                                showAddDialog = false
                                Toast.makeText(context, "New Subject Saved!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("teacher_submit_subject")
                        ) {
                            Text("Create Subject")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

// ==================== RANKINGS TAB ====================
@Composable
fun TeacherRankingsTab(
    viewModel: SmartResultViewModel,
    school: School,
    activeClass: SchoolClass?,
    classStudents: List<Student>,
    classSubjects: List<Subject>,
    cumulativeScores: List<StudentCumulativeScore>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Class Performance Rank Board",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        if (cumulativeScores.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No Rankings Computed Yet", fontWeight = FontWeight.Bold)
                    Text("You must first record student scores in entering marks before ranking is auto calculated list.", textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cumulativeScores) { scoreDetail ->
                    val student = scoreDetail.student
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Position Avatar Badge
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (scoreDetail.positionInt) {
                                            1 -> Color(0xFFFFD700) // Gold
                                            2 -> Color(0xFFC0C0C0) // Silver
                                            3 -> Color(0xFFCD7F32) // Bronze
                                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scoreDetail.positionString,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (scoreDetail.positionInt <= 3) Color.Black else MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.fullName, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                Text(
                                    "Reg: ${student.admissionNumber} | subjects count: ${scoreDetail.subjectCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Avg Percentage: ${"%.2f".format(scoreDetail.averageScore)}% | Overall Total: ${scoreDetail.totalScore}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        // Retrieve results block
                                        val results = viewModel.getAllResultsForStudent(student.admissionNumber, school.id).first()
                                        val filteredResults = results.filter {
                                            it.session == school.currentSession && it.term == school.currentTerm &&
                                            classSubjects.any { sub -> sub.id == it.subjectId }
                                        }
                                        if (filteredResults.isEmpty()) {
                                            Toast.makeText(context, "No scores entered yet for this student to generate PDF report card.", Toast.LENGTH_LONG).show()
                                            return@launch
                                        }

                                        val pdfFile = viewModel.downloadReportCard(
                                            context = context,
                                            student = student,
                                            schoolClass = activeClass!!,
                                            results = filteredResults,
                                            subjects = classSubjects,
                                            cumulativeScores = cumulativeScores
                                        )

                                        if (pdfFile != null) {
                                            shareReportPdf(context, pdfFile)
                                            Toast.makeText(context, "Report card generated successfully: ${pdfFile.name}", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Error printing pdf report card", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("teacher_download_pdf_${student.admissionNumber}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Download Report PDF", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}
