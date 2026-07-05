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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.viewmodel.SmartResultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultEntryScreen(
    viewModel: SmartResultViewModel,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    boundaries: List<GradeBoundary>,
    onGoBack: () -> Unit
) {
    var activeStep by remember { mutableStateOf(1) } // 1, 2, or 3

    // Step 1: Selection states
    val selectSession by viewModel.selectedSession.collectAsState()
    val selectTerm by viewModel.selectedTerm.collectAsState()
    val selectClassId by viewModel.selectedClassId.collectAsState()

    // Step 2: Chosen student
    var activeStudent by remember { mutableStateOf<Student?>(null) }

    // Step 3: Temporary input list for subjects matching this student
    // Map of Subject.id to ScoreInputs(testScore, examScore, teacherRem, principalRem)
    var subjectInputs by remember { mutableStateOf(mapOf<Int, ScoreInputState>()) }

    // Session choices
    val sessionOptions = listOf("2025/2026", "2026/2027", "2027/2028")
    val termOptions = listOf("First Term", "Second Term", "Third Term")

    // Filter students under this class
    val classSelectedStudents = students.filter { it.classId == selectClassId }

    // Get Result Records entered for the selected class/session/term to display completion badges
    val classRecords by viewModel.classResults.collectAsState()

    val currentClassSelected = remember(classes, selectClassId) { classes.find { it.id == selectClassId } }
    val classSubjects = remember(subjects, currentClassSelected) {
        subjects.filter { sub ->
            currentClassSelected != null && sub.schoolType == currentClassSelected.schoolType
        }
    }

    // Trigger state setup when starting Step 3 for a specific student
    LaunchedEffect(activeStudent, selectSession, selectTerm, selectClassId, classSubjects) {
        val student = activeStudent
        val classId = selectClassId
        if (student != null && classId != null) {
            // Retrieve current records for this student
            val studentRecords = classRecords.filter { it.admissionNumber == student.admissionNumber }
            
            // Build default input structures for all school subjects
            val initial = mutableMapOf<Int, ScoreInputState>()
            classSubjects.forEach { subj ->
                val matchingRecord = studentRecords.find { it.subjectId == subj.id }
                if (matchingRecord != null) {
                    initial[subj.id] = ScoreInputState(
                        testScore = matchingRecord.testScore.toString(),
                        examScore = matchingRecord.examScore.toString(),
                        teacherRemark = matchingRecord.teacherRemark,
                        principalRemark = matchingRecord.principalRemark
                    )
                } else {
                    initial[subj.id] = ScoreInputState()
                }
            }
            subjectInputs = initial
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Examination Entry Module", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        val stepTitle = when (activeStep) {
                            1 -> "Step 1: Set Academic Context"
                            2 -> "Step 2: Choose Candidate student"
                            else -> "Step 3: Insert Subject Scores"
                        }
                        Text(stepTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeStep > 1) {
                                activeStep -= 1
                            } else {
                                onGoBack()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("result_entry_appbar")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Stepper indicator header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepBadge(step = 1, active = activeStep >= 1, description = "Scope")
                HorizontalDivider(modifier = Modifier.width(32.dp), color = if (activeStep >= 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                StepBadge(step = 2, active = activeStep >= 2, description = "Students")
                HorizontalDivider(modifier = Modifier.width(32.dp), color = if (activeStep >= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                StepBadge(step = 3, active = activeStep >= 3, description = "Evaluate")
            }

            // Wizard Screens
            when (activeStep) {
                1 -> {
                    // STEP 1: SELECT CONTEXT
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "Select Academic Term Details:",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        // Session Dropdown Selector
                        var sessExp by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = sessExp,
                            onExpandedChange = { sessExp = it }
                        ) {
                            OutlinedTextField(
                                value = selectSession,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Choose Academic Session") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sessExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = sessExp, onDismissRequest = { sessExp = false }) {
                                sessionOptions.forEach { opt ->
                                    DropdownMenuItem(text = { Text(opt) }, onClick = { viewModel.setSession(opt); sessExp = false })
                                }
                            }
                        }

                        // Term Dropdown Selector
                        var termExp by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = termExp,
                            onExpandedChange = { termExp = it }
                        ) {
                            OutlinedTextField(
                                value = selectTerm,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Choose Academic Term") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = termExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = termExp, onDismissRequest = { termExp = false }) {
                                termOptions.forEach { opt ->
                                    DropdownMenuItem(text = { Text(opt) }, onClick = { viewModel.setTerm(opt); termExp = false })
                                }
                            }
                        }

                        // Class Dropdown Selector
                        var classExp by remember { mutableStateOf(false) }
                        val currentClassSelected = classes.find { it.id == selectClassId }
                        val activeClassText = currentClassSelected?.name ?: "Select Target Class"
                        
                        ExposedDropdownMenuBox(
                            expanded = classExp,
                            onExpandedChange = { classExp = it }
                        ) {
                            OutlinedTextField(
                                value = activeClassText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Target Class Level") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = classExp, onDismissRequest = { classExp = false }) {
                                classes.forEach { schoolClass ->
                                    DropdownMenuItem(
                                        text = { Text(schoolClass.name) },
                                        onClick = {
                                            viewModel.selectClass(schoolClass.id)
                                            classExp = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { activeStep = 2 },
                            enabled = selectClassId != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("step1_continue")
                        ) {
                            Text("Continue to Student Directory", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
                2 -> {
                    // STEP 2: CHOOSE CANDIDATE STUDENT
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        val chosenClass = classes.find { it.id == selectClassId }?.name ?: "Scope Class"
                        Text(
                            text = "Students under class: $chosenClass",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        if (classSelectedStudents.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("No Student Records Found", fontWeight = FontWeight.Bold)
                                    Text("Please insert students in this class inside Student panel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(classSelectedStudents) { student ->
                                    // Count results logged for this student to show a completion badge
                                    val studentRecordsForClass = classRecords.filter { 
                                        it.admissionNumber == student.admissionNumber && 
                                        classSubjects.any { sub -> sub.id == it.subjectId }
                                    }
                                    val resultsEntered = studentRecordsForClass.size
                                    val isFullyEvaluated = resultsEntered >= classSubjects.size && classSubjects.isNotEmpty()

                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isFullyEvaluated) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                activeStudent = student
                                                activeStep = 3
                                            }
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
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(student.passportPhoto.take(2), fontSize = 20.sp)
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(student.fullName, fontWeight = FontWeight.Black)
                                                    Text("Admission Num: ${student.admissionNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                                }
                                            }

                                            // Results Entered indicator
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isFullyEvaluated) Color(0xFF10B981).copy(alpha = 0.15f)
                                                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                                                    )
                                                    .padding(vertical = 4.dp, horizontal = 8.dp)
                                            ) {
                                                Text(
                                                    text = if (isFullyEvaluated) "Complete ✅" else "Entered: $resultsEntered/${classSubjects.size}",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isFullyEvaluated) Color(0xFF047857) else MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // STEP 3: EVALUATE INDIVIDUAL SCORE INPUTS
                    val currentStudent = activeStudent
                    val currentClassId = selectClassId
                    if (currentStudent != null && currentClassId != null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Student Profile Header bar inside Form list
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(0.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(currentStudent.passportPhoto.take(2), fontSize = 32.sp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(currentStudent.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Reg: ${currentStudent.admissionNumber} | Session: $selectSession | $selectTerm", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            // Dynamic scrollable entry form for each academic subject
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(classSubjects) { subject ->
                                    val inputState = subjectInputs[subject.id] ?: ScoreInputState()

                                    // Auto sum
                                    val tSc = inputState.testScore.toFloatOrNull() ?: 0f
                                    val eSc = inputState.examScore.toFloatOrNull() ?: 0f
                                    val totalVal = tSc + eSc

                                    // Dynamically find fitting grade
                                    var calculatedGrade = "F"
                                    for (b in boundaries) {
                                        if (totalVal >= b.minScore && totalVal <= b.maxScore) {
                                            calculatedGrade = b.grade
                                            break
                                        }
                                    }

                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = subject.name,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 16.sp,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                // Calculated Total and Grade Display badge
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
                                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                                    ) {
                                                        Text("Total: ${"%.1f".format(totalVal)}", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(MaterialTheme.colorScheme.primary)
                                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                                    ) {
                                                        Text("Grade: $calculatedGrade", fontWeight = FontWeight.Black, color = Color.White, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }

                                            // Score Input fields
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                var isTestError = tSc > 40f
                                                OutlinedTextField(
                                                    value = inputState.testScore,
                                                    onValueChange = {
                                                        val filtered = it.filter { char -> char.isDigit() || char == '.' }
                                                        val newState = inputState.copy(testScore = filtered)
                                                        subjectInputs = subjectInputs + (subject.id to newState)
                                                    },
                                                    label = { Text("Test (Max 40)") },
                                                    isError = isTestError,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                var isExamError = eSc > 60f
                                                OutlinedTextField(
                                                    value = inputState.examScore,
                                                    onValueChange = {
                                                        val filtered = it.filter { char -> char.isDigit() || char == '.' }
                                                        val newState = inputState.copy(examScore = filtered)
                                                        subjectInputs = subjectInputs + (subject.id to newState)
                                                    },
                                                    label = { Text("Exam (Max 60)") },
                                                    isError = isExamError,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            // Teacher/Principal Remarks
                                            OutlinedTextField(
                                                value = inputState.teacherRemark,
                                                onValueChange = {
                                                    val newState = inputState.copy(teacherRemark = it)
                                                    subjectInputs = subjectInputs + (subject.id to newState)
                                                },
                                                label = { Text("Custom Remarks / Comments") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            // Footer Save Button
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(16.dp)
                            ) {
                                Button(
                                    onClick = {
                                        // Save all score inputs in Database through ViewModel
                                        classSubjects.forEach { subj ->
                                            val state = subjectInputs[subj.id] ?: ScoreInputState()
                                            
                                            // Only save result record if the teacher actually entered some score or remark
                                            if (state.testScore.isNotBlank() || state.examScore.isNotBlank() || state.teacherRemark.isNotBlank()) {
                                                val finalTestVal = state.testScore.toFloatOrNull() ?: 0f
                                                val finalExamVal = state.examScore.toFloatOrNull() ?: 0f

                                                viewModel.saveResultRecord(
                                                    admissionNumber = currentStudent.admissionNumber,
                                                    classId = currentClassId,
                                                    subjectId = subj.id,
                                                    session = selectSession,
                                                    term = selectTerm,
                                                    testScore = if (finalTestVal > 40f) 40f else finalTestVal,
                                                    examScore = if (finalExamVal > 60f) 60f else finalExamVal,
                                                    teacherRemark = state.teacherRemark
                                                )
                                            }
                                        }
                                        // Transition back to step 2
                                        activeStep = 2
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("save_student_grades")
                                ) {
                                    Text("Save Scores & Compute Outlets", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class ScoreInputState(
    val testScore: String = "",
    val examScore: String = "",
    val teacherRemark: String = "",
    val principalRemark: String = ""
)

@Composable
fun StepBadge(
    step: Int,
    active: Boolean,
    description: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$step",
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Text(
            text = description,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
