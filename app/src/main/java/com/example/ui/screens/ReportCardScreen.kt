package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.*
import com.example.ui.viewmodel.SmartResultViewModel
import com.example.ui.viewmodel.StudentCumulativeScore
import kotlinx.coroutines.flow.flowOf
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportCardScreen(
    viewModel: SmartResultViewModel,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    boundaries: List<GradeBoundary>,
    onGoBack: () -> Unit
) {
    val context = LocalContext.current

    // Navigation and filters
    val selectSession by viewModel.selectedSession.collectAsState()
    val selectTerm by viewModel.selectedTerm.collectAsState()
    val selectClassId by viewModel.selectedClassId.collectAsState()

    // Active chosen Student to preview
    var activeStudentPreview by remember { mutableStateOf<Student?>(null) }

    // Dropdowns for quick scope toggling inside preview
    var activeClassSelectedId by remember { mutableStateOf<Int?>(selectClassId) }

    // Collect Dynamic Rankings Flow based on context choice
    val activeRankingList = remember(activeClassSelectedId, selectSession, selectTerm) {
        val classId = activeClassSelectedId
        if (classId != null) {
            viewModel.calculateClassRankings(classId, selectSession, selectTerm)
        } else {
            flowOf<List<StudentCumulativeScore>>(emptyList())
        }
    }.collectAsState(initial = emptyList())

    // Collect report card result items for active preview candidate
    val activeStudentResults = remember(activeStudentPreview, activeClassSelectedId, selectSession, selectTerm) {
        val student = activeStudentPreview
        val school = viewModel.currentSchool.value
        if (student != null && school != null) {
            viewModel.getAllResultsForStudent(student.admissionNumber, school.id)
        } else {
            flowOf<List<ResultRecord>>(emptyList())
        }
    }.collectAsState(initial = emptyList())

    val activeSelectedClass = classes.find { it.id == activeClassSelectedId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report Card Archive", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (activeStudentPreview != null) {
                            activeStudentPreview = null
                        } else {
                            onGoBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("report_card_appbar")
            )
        },
        floatingActionButton = {
            if (activeStudentPreview != null && activeSelectedClass != null && activeRankingList.value.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        val currentStudent = activeStudentPreview ?: return@FloatingActionButton
                        val scores = activeRankingList.value
                        val results = activeStudentResults.value

                        val activeClassSubjects = subjects.filter { sub ->
                            activeSelectedClass != null && sub.schoolType == activeSelectedClass.schoolType
                        }
                        val filteredResults = results.filter { res ->
                            activeClassSubjects.any { sub -> sub.id == res.subjectId }
                        }

                        val reportFile = viewModel.downloadReportCard(
                            context = context,
                            student = currentStudent,
                            schoolClass = activeSelectedClass,
                            results = filteredResults,
                            subjects = activeClassSubjects,
                            cumulativeScores = scores
                        )

                        if (reportFile != null) {
                            shareReportPdf(context, reportFile)
                            Toast.makeText(context, "A4 Report card PDF compiled successfully!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Failed to compile report card canvas.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("export_pdf_fab")
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Export A4 PDF")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (activeStudentPreview == null) {
                // CANDIDATE CHOICE SCREEN
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select Classroom Group To View:", fontWeight = FontWeight.Bold)

                    // Class Dropdown Selector
                    var showDropdownList by remember { mutableStateOf(false) }
                    val groupText = classes.find { it.id == activeClassSelectedId }?.name ?: "Choose class..."
                    ExposedDropdownMenuBox(
                        expanded = showDropdownList,
                        onExpandedChange = { showDropdownList = it }
                    ) {
                        OutlinedTextField(
                            value = groupText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Selected Classroom") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showDropdownList) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = showDropdownList, onDismissRequest = { showDropdownList = false }) {
                            classes.forEach { schoolClass ->
                                DropdownMenuItem(
                                    text = { Text(schoolClass.name) },
                                    onClick = {
                                        activeClassSelectedId = schoolClass.id
                                        showDropdownList = false
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("Students Ordered by Cumulative Marks:", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                    if (activeRankingList.value.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), modifier = Modifier.size(56.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("No Evaluated Results Found", fontWeight = FontWeight.Bold)
                                Text("Please input subject marks first under Evaluations module.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeRankingList.value) { record ->
                                Card(
                                    onClick = { activeStudentPreview = record.student },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = when (record.positionInt) {
                                                        1 -> "🏆"
                                                        2 -> "🥈"
                                                        3 -> "🥉"
                                                        else -> record.positionString
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(record.student.fullName, fontWeight = FontWeight.Bold)
                                                Text("Reg: ${record.student.admissionNumber} | Scores: ${record.subjectCount} Subjects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${"%.1f".format(record.totalScore)} Pts",
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Avg: ${"%.2f".format(record.averageScore)} %",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // DETAILED DIGITAL REPORT CARD CANVAS PREVIEW
                val student = activeStudentPreview ?: return@Scaffold
                val summaryStats = activeRankingList.value.find { it.student.admissionNumber == student.admissionNumber }
                
                val avgRaw = summaryStats?.averageScore ?: 0f
                val totalSum = summaryStats?.totalScore ?: 0f
                val rankText = summaryStats?.positionString ?: "-"
                val totalStudentsInClass = activeRankingList.value.size

                val activeClassSubjects = remember(subjects, activeSelectedClass) {
                    subjects.filter { sub ->
                        activeSelectedClass != null && sub.schoolType == activeSelectedClass.schoolType
                    }
                }
                val activeResults = remember(activeStudentResults.value, activeClassSubjects) {
                    activeStudentResults.value.filter { res ->
                        activeClassSubjects.any { sub -> sub.id == res.subjectId }
                    }
                }

                // Local editable comments state
                val firstResultRecord = activeResults.firstOrNull()
                var localTeacherComment by remember(student, selectSession, selectTerm) {
                    mutableStateOf(firstResultRecord?.teacherRemark ?: "")
                }
                var localPrincipalComment by remember(student, selectSession, selectTerm) {
                    mutableStateOf(firstResultRecord?.principalRemark ?: "")
                }

                // Synchronize with database flow changes
                LaunchedEffect(firstResultRecord) {
                    if (firstResultRecord != null) {
                        localTeacherComment = firstResultRecord.teacherRemark
                        localPrincipalComment = firstResultRecord.principalRemark
                    }
                }

                // Calculate custom auto totals
                val overallTestSum = activeResults.sumOf { it.testScore.toDouble() }.toFloat()
                val overallExamSum = activeResults.sumOf { it.examScore.toDouble() }.toFloat()
                val maxPossible = activeResults.size * 100f
                val overallPercentageScore = if (maxPossible > 0f) {
                    ((overallTestSum + overallExamSum) / maxPossible) * 100f
                } else {
                    0f
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // School Sheet Header Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = (viewModel.currentSchool.collectAsState().value?.name ?: "School").uppercase(),
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "OFFICIAL ACADEMIC EVALUATION REPORT",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Student: ${student.fullName}", fontWeight = FontWeight.Bold)
                                    Text("Reg: ${student.admissionNumber}", style = MaterialTheme.typography.bodySmall)
                                    Text("Class: ${activeSelectedClass?.name ?: "Class"}", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(student.passportPhoto.take(2), fontSize = 28.sp)
                                }
                            }
                        }
                    }

                    // Tally statistics Card with auto overall totals and average percentage score
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Row 1: Class Rank, Overall Test Total, Overall Exam Total
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Class Rank", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(rankText, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("out of $totalStudentsInClass", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(modifier = Modifier.width(1.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Test Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${"%.1f".format(overallTestSum)}", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("Max ${activeResults.size * 40}", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(modifier = Modifier.width(1.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Exam Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${"%.1f".format(overallExamSum)}", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("Max ${activeResults.size * 60}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            
                            // Row 2: Cumulative Points Total, Term Average, Overall Percentage Score
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Cumulative", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${"%.1f".format(totalSum)}", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("Points total", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(modifier = Modifier.width(1.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Term Avg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${"%.2f".format(avgRaw)}%", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("Score average", style = MaterialTheme.typography.bodySmall)
                                }
                                Box(modifier = Modifier.width(1.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    Text("Overall %", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${"%.2f".format(overallPercentageScore)}%", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge)
                                    Text("Weighted score", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    // Subjects Performance breakdown Sheet table
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Subject Performance Breakdown", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                            
                            // Table Headers row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text("Subject", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f), style = MaterialTheme.typography.bodySmall)
                                Text("Test", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text("Exam", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text("Total", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text("Grade", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            }

                            activeResults.forEach { record ->
                                val subj = activeClassSubjects.find { it.id == record.subjectId }?.name ?: "Subject"
                                val finalRecordTotal = record.testScore + record.examScore

                                // Dynamic grade boundary check
                                var fittingGrade = "F"
                                for (boundary in boundaries) {
                                    if (finalRecordTotal >= boundary.minScore && finalRecordTotal <= boundary.maxScore) {
                                        fittingGrade = boundary.grade
                                        break
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(subj, modifier = Modifier.weight(1.8f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text("%.1f".format(record.testScore), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text("%.1f".format(record.examScore), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text("%.1f".format(finalRecordTotal), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(fittingGrade, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    // Comments and Approval block (customisable inputs with single click save)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Remarks & Custom Endorsement Comments", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            
                            OutlinedTextField(
                                value = localTeacherComment,
                                onValueChange = { localTeacherComment = it },
                                label = { Text("Teacher's Comment") },
                                placeholder = { Text("Enter student's performance teacher remark...") },
                                modifier = Modifier.fillMaxWidth().testTag("teacher_comment_input"),
                                minLines = 2,
                                maxLines = 4
                            )

                            OutlinedTextField(
                                value = localPrincipalComment,
                                onValueChange = { localPrincipalComment = it },
                                label = { Text("Head Teacher / Admin Comment") },
                                placeholder = { Text("Enter student's general principal evaluation...") },
                                modifier = Modifier.fillMaxWidth().testTag("principal_comment_input"),
                                minLines = 2,
                                maxLines = 4
                            )

                            Button(
                                onClick = {
                                    if (firstResultRecord != null) {
                                        viewModel.updateStudentRemarks(
                                            admissionNumber = student.admissionNumber,
                                            session = selectSession,
                                            term = selectTerm,
                                            teacherRemark = localTeacherComment,
                                            principalRemark = localPrincipalComment
                                        )
                                        Toast.makeText(context, "Remarks saved successfully!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "No evaluation results to assign remarks to.", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.align(Alignment.End).testTag("save_remarks_btn"),
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Save Comments", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Remarks")
                            }
                        }
                    }
                }
            }
        }
    }
}

// Share PDF report with other installed apps natively
fun shareReportPdf(context: Context, pdfFile: File) {
    try {
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, pdfFile)
        
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        context.startActivity(Intent.createChooser(shareIntent, "Save or Print SmartResult Card"))
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Error compiling sharing intent flow.", Toast.LENGTH_SHORT).show()
    }
}
