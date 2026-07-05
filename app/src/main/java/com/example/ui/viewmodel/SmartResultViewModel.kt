package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.SmartResultDatabase
import com.example.data.model.*
import com.example.data.repository.SmartResultRepository
import com.example.util.CloudSyncManager
import com.example.util.PdfGenerator
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SmartResultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SmartResultRepository
    val allSchools: StateFlow<List<School>>
    val gradeBoundaries: StateFlow<List<GradeBoundary>>
    val allActivationCodes: StateFlow<List<ActivationCode>>

    // Session State
    private val _selectedSchoolId = MutableStateFlow<Int?>(null)
    val selectedSchoolId: StateFlow<Int?> = _selectedSchoolId.asStateFlow()

    // User Account State
    private val _currentUserAccount = MutableStateFlow<UserAccount?>(null)
    val currentUserAccount: StateFlow<UserAccount?> = _currentUserAccount.asStateFlow()

    // Active teacher selected class
    private val _teacherClassId = MutableStateFlow<Int?>(null)
    val teacherClassId: StateFlow<Int?> = _teacherClassId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentSchool: StateFlow<School?> = _selectedSchoolId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getSchoolById(id)
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val allClasses: StateFlow<List<SchoolClass>> = _selectedSchoolId
        .flatMapLatest { id ->
            if (id != null) repository.getClassesBySchool(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allSubjects: StateFlow<List<Subject>> = _selectedSchoolId
        .flatMapLatest { id ->
            if (id != null) repository.getSubjectsBySchool(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allStudents: StateFlow<List<Student>> = _selectedSchoolId
        .flatMapLatest { id ->
            if (id != null) repository.getStudentsBySchool(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query mapping
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Student>> = combine(_searchQuery, _selectedSchoolId) { query, schoolId ->
        Pair(query, schoolId)
    }.flatMapLatest { (query, schoolId) ->
        if (schoolId == null) {
            flowOf(emptyList())
        } else if (query.trim().isEmpty()) {
            repository.getStudentsBySchool(schoolId)
        } else {
            repository.searchStudents(query, schoolId)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live result records cache for the active Session/Term/Class selection
    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId = _selectedClassId.asStateFlow()

    private val _selectedSession = MutableStateFlow("2025/2026")
    val selectedSession = _selectedSession.asStateFlow()

    private val _selectedTerm = MutableStateFlow("First Term")
    val selectedTerm = _selectedTerm.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val classResults: StateFlow<List<ResultRecord>> = combine(
        _selectedClassId, _selectedSession, _selectedTerm, _selectedSchoolId
    ) { classId, session, term, schoolId ->
        if (classId != null && schoolId != null) {
            repository.getResultsForClass(classId, session, term, schoolId)
        } else {
            flowOf(emptyList())
        }
    }.flatMapLatest { it }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val database = SmartResultDatabase.getDatabase(application, viewModelScope)
        repository = SmartResultRepository(database.smartResultDao())
        allSchools = repository.getAllSchools().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        gradeBoundaries = repository.getGradeBoundaries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        allActivationCodes = repository.getAllActivationCodes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Auto-login to school if only one exists
        viewModelScope.launch {
            allSchools.collect { schools ->
                if (_selectedSchoolId.value == null && schools.isNotEmpty()) {
                    _selectedSchoolId.value = schools.first().id
                }
            }
        }

        // Centralized Backup & Cloud Sync with Firebase Backend
        viewModelScope.launch {
            try {
                // Sync all schools registration index and vouchers
                CloudSyncManager.syncGlobalData(repository)
            } catch (e: Exception) {
                Log.e("SmartResultViewModel", "Background global sync error: ${e.message}")
            }
        }

        // Live selection sync: whenever selectedSchoolId is set or updated, pull and push its data dynamically
        viewModelScope.launch {
            _selectedSchoolId.collect { currentId ->
                if (currentId != null) {
                    try {
                        val activeSchool = repository.getSchoolById(currentId).first()
                        if (activeSchool != null) {
                            CloudSyncManager.syncSchoolData(repository, activeSchool)
                        }
                    } catch (e: Exception) {
                        Log.e("SmartResultViewModel", "Selected school live sync error: ${e.message}")
                    }
                }
            }
        }
    }

    fun syncCloud(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                CloudSyncManager.syncGlobalData(repository)
                val activeId = _selectedSchoolId.value
                if (activeId != null) {
                    val activeSchool = allSchools.value.find { it.id == activeId }
                    if (activeSchool != null) {
                        CloudSyncManager.syncSchoolData(repository, activeSchool)
                        withContext(Dispatchers.Main) {
                            onResult(true, "App updated and database sync successful!")
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            onResult(true, "Global registry updated. No active school selected.")
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onResult(true, "Global database sync completed.")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Sync failed: ${e.message}")
                }
            }
        }
    }

    fun triggerScopeSync() {
        viewModelScope.launch {
            try {
                CloudSyncManager.syncGlobalData(repository)
                val activeId = _selectedSchoolId.value
                if (activeId != null) {
                    val activeSchool = allSchools.value.find { it.id == activeId }
                    if (activeSchool != null) {
                        CloudSyncManager.syncSchoolData(repository, activeSchool)
                    }
                }
            } catch (e: Exception) {
                // Silent background catch
            }
        }
    }

    fun setSchoolSessionAndTerm(schoolId: Int, session: String, term: String) {
        viewModelScope.launch(Dispatchers.IO) {
            currentSchool.value?.let { school ->
                if (school.id == schoolId) {
                    repository.updateSchool(school.copy(currentSession = session, currentTerm = term))
                }
            }
        }
    }

    fun setSession(session: String) {
        _selectedSession.value = session
    }

    fun setTerm(term: String) {
        _selectedTerm.value = term
    }

    fun selectClass(classId: Int?) {
        _selectedClassId.value = classId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun logout() {
        _selectedSchoolId.value = null
        logoutUserAccount()
    }

    fun login(schoolId: Int) {
        _selectedSchoolId.value = schoolId
        logoutUserAccount()
    }

    fun authenticateSchool(email: String, licenceKeyStr: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Instantly sync profiles from cloud prior to authentication
                CloudSyncManager.syncGlobalData(repository)
            } catch (e: Exception) {
                Log.e("SmartResultViewModel", "Pre-login sync error: ${e.message}")
            }
            val schoolsList = allSchools.value
            val matchedSchool = schoolsList.find { it.email.equals(email.trim(), ignoreCase = true) }
            if (matchedSchool == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "School profile not found with this email.")
                }
                return@launch
            }
            if (matchedSchool.licenceKey.trim().isEmpty()) {
                withContext(Dispatchers.Main) {
                    onResult(false, "School profile registered but pending licence key configuration. Please wait for Super Admin to assign a key passcode.")
                }
                return@launch
            }
            if (!matchedSchool.licenceKey.trim().equals(licenceKeyStr.trim(), ignoreCase = true)) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Invalid licence key passcode entered.")
                }
                return@launch
            }
            
            _selectedSchoolId.value = matchedSchool.id
            logoutUserAccount()
            withContext(Dispatchers.Main) {
                onResult(true, "Authentication successful!")
            }
        }
    }

    fun registerUserAccount(username: String, passwordPlain: String, role: String, assignedClassId: Int?, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val schoolId = _selectedSchoolId.value
            if (schoolId == null) {
                withContext(Dispatchers.Main) {
                    onComplete(false, "No school selected")
                }
                return@launch
            }
            val existing = repository.getUserAccountByUsername(username, schoolId)
            if (existing != null) {
                withContext(Dispatchers.Main) {
                    onComplete(false, "Username already exists")
                }
                return@launch
            }
            val newAccount = UserAccount(
                username = username,
                passwordPlain = passwordPlain,
                role = role,
                assignedClassId = assignedClassId,
                schoolId = schoolId
            )
            repository.insertUserAccount(newAccount)
            _currentUserAccount.value = newAccount
            if (role == "Teacher") {
                _teacherClassId.value = assignedClassId
            }
            withContext(Dispatchers.Main) {
                onComplete(true, "Account created successfully")
            }
        }
    }

    fun loginUserAccount(username: String, passwordPlain: String, role: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val schoolId = _selectedSchoolId.value
            if (schoolId == null) {
                withContext(Dispatchers.Main) {
                    onComplete(false, "No school selected")
                }
                return@launch
            }
            val account = repository.authenticateUser(username, passwordPlain, schoolId)
            if (account != null) {
                if (account.role != role) {
                    withContext(Dispatchers.Main) {
                        onComplete(false, "This user account is registered as ${account.role}, not $role")
                    }
                    return@launch
                }
                _currentUserAccount.value = account
                if (account.role == "Teacher") {
                    _teacherClassId.value = account.assignedClassId
                }
                withContext(Dispatchers.Main) {
                    onComplete(true, "Logged in successfully")
                }
            } else {
                withContext(Dispatchers.Main) {
                    onComplete(false, "Invalid credentials")
                }
            }
        }
    }

    fun selectTeacherClass(classId: Int?) {
        _teacherClassId.value = classId
    }

    fun logoutUserAccount() {
        _currentUserAccount.value = null
        _teacherClassId.value = null
    }

    fun signUpSchool(
        name: String,
        address: String,
        phone: String,
        email: String,
        schoolType: String,
        logoPath: String = "",
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val schoolsList = allSchools.value
            val duplicate = schoolsList.find { it.email.trim().uppercase() == email.trim().uppercase() }
            if (duplicate != null) {
                withContext(Dispatchers.Main) {
                    onComplete(false, "A school profile with this email already exists.")
                }
                return@launch
            }

            val newSchool = School(
                name = name,
                address = address,
                phone = phone,
                email = email.trim(),
                schoolType = schoolType,
                logoPath = logoPath
            )
            val generatedId = repository.insertSchool(newSchool)

            // Automatically create classes based on School Type
            val classesToInsert = mutableListOf<SchoolClass>()
            if (schoolType == "Primary" || schoolType == "Both") {
                for (i in 1..6) {
                    classesToInsert.add(SchoolClass(name = "Primary $i", schoolId = generatedId, schoolType = "Primary"))
                }
            }
            if (schoolType == "Secondary" || schoolType == "Both") {
                classesToInsert.add(SchoolClass(name = "JSS1", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "JSS2", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "JSS3", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS1", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS2", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS3", schoolId = generatedId, schoolType = "Secondary"))
            }
            repository.insertClasses(classesToInsert)

            // Automatically create default subjects
            val subjectsToInsert = mutableListOf<Subject>()
            if (schoolType == "Primary" || schoolType == "Both") {
                val primarySubjects = listOf(
                    "English Language", "Mathematics", "Basic Science", "Social Studies",
                    "Civic Education", "CRS", "Computer Studies", "Verbal Reasoning",
                    "Quantitative Reasoning", "Handwriting", "Agricultural Science"
                )
                primarySubjects.forEach { pName ->
                    subjectsToInsert.add(Subject(name = pName, schoolId = generatedId, schoolType = "Primary"))
                }
            }
            if (schoolType == "Secondary" || schoolType == "Both") {
                val secondarySubjects = listOf(
                    "English Language", "Mathematics", "Biology", "Chemistry", "Physics",
                    "Economics", "Government", "Literature", "Commerce", "Geography",
                    "Civic Education", "Agricultural Science", "Computer Studies"
                )
                secondarySubjects.forEach { sName ->
                    subjectsToInsert.add(Subject(name = sName, schoolId = generatedId, schoolType = "Secondary"))
                }
            }
            repository.insertSubjects(subjectsToInsert)

            withContext(Dispatchers.Main) {
                onComplete(true, "School profile created successfully! Please obtain your licence passcode from Super Admin to sign in.")
            }
            triggerScopeSync()
        }
    }

    fun updateSchoolSubscription(schoolId: Int, isActive: Boolean, expiryDate: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val schoolsList = allSchools.value
            val school = schoolsList.find { it.id == schoolId }
            if (school != null) {
                val updated = school.copy(isActive = isActive, subscriptionExpiry = expiryDate)
                repository.updateSchool(updated)
                CloudSyncManager.pushSingleSchoolProfileOnly(updated)
            }
        }
    }

    fun registerNewSchoolFromAdmin(
        name: String,
        address: String,
        phone: String,
        email: String,
        schoolType: String,
        logoPath: String = "",
        isActive: Boolean = true,
        subscriptionExpiry: String = "2027-06-06"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val newSchool = School(
                name = name,
                address = address,
                phone = phone,
                email = email,
                schoolType = schoolType,
                logoPath = logoPath,
                currentSession = "2025/2026",
                currentTerm = "First Term",
                isActive = isActive,
                subscriptionExpiry = subscriptionExpiry
            )
            val generatedId = repository.insertSchool(newSchool)
            
            // Automatically create classes based on School Type
            val classesToInsert = mutableListOf<SchoolClass>()
            if (schoolType == "Primary" || schoolType == "Both") {
                for (i in 1..6) {
                    classesToInsert.add(SchoolClass(name = "Primary $i", schoolId = generatedId, schoolType = "Primary"))
                }
            }
            if (schoolType == "Secondary" || schoolType == "Both") {
                classesToInsert.add(SchoolClass(name = "JSS1", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "JSS2", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "JSS3", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS1", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS2", schoolId = generatedId, schoolType = "Secondary"))
                classesToInsert.add(SchoolClass(name = "SS3", schoolId = generatedId, schoolType = "Secondary"))
            }
            repository.insertClasses(classesToInsert)

            // Automatically create default subjects
            val subjectsToInsert = mutableListOf<Subject>()
            if (schoolType == "Primary" || schoolType == "Both") {
                val primarySubjects = listOf(
                    "English Language", "Mathematics", "Basic Science", "Social Studies",
                    "Civic Education", "CRS", "Computer Studies", "Verbal Reasoning",
                    "Quantitative Reasoning", "Handwriting", "Agricultural Science"
                )
                primarySubjects.forEach { n ->
                    subjectsToInsert.add(Subject(name = n, schoolId = generatedId, schoolType = "Primary"))
                }
            }
            if (schoolType == "Secondary" || schoolType == "Both") {
                val secondarySubjects = listOf(
                    "English Language", "Mathematics", "Biology", "Chemistry", "Physics",
                    "Economics", "Government", "Literature", "Commerce", "Geography",
                    "Civic Education", "Agricultural Science", "Computer Studies"
                )
                secondarySubjects.forEach { n ->
                    subjectsToInsert.add(Subject(name = n, schoolId = generatedId, schoolType = "Secondary"))
                }
            }
            repository.insertSubjects(subjectsToInsert)
        }
    }

    // --- MANAGE CLASSES ---
    fun addClass(name: String, schoolType: String) {
        val schoolId = _selectedSchoolId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertClass(SchoolClass(name = name, schoolId = schoolId, schoolType = schoolType))
        }
    }

    fun editClass(schoolClass: SchoolClass) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateClass(schoolClass)
        }
    }

    fun deleteClass(schoolClass: SchoolClass) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteClass(schoolClass)
        }
    }

    // --- MANAGE SUBJECTS ---
    fun addSubject(name: String, schoolType: String) {
        val schoolId = _selectedSchoolId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertSubject(Subject(name = name, schoolId = schoolId, schoolType = schoolType))
        }
    }

    fun editSubject(subject: Subject) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSubject(subject)
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSubject(subject)
        }
    }

    // --- MANAGE STUDENTS ---
    fun addStudent(
        admissionNumber: String,
        fullName: String,
        gender: String,
        dateOfBirth: String,
        classId: Int,
        parentName: String,
        parentPhone: String,
        passportPhoto: String = ""
    ) {
        val schoolId = _selectedSchoolId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertStudent(
                Student(
                    admissionNumber = admissionNumber,
                    fullName = fullName,
                    gender = gender,
                    dateOfBirth = dateOfBirth,
                    classId = classId,
                    parentName = parentName,
                    parentPhone = parentPhone,
                    schoolId = schoolId,
                    passportPhoto = passportPhoto
                )
            )
        }
    }

    fun editStudent(student: Student) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateStudent(student)
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteStudent(student)
            repository.deleteResultsByStudent(student.admissionNumber)
        }
    }

    // --- RESULT ENTRY & CALCULATIONS ---
    fun saveResultRecord(
        admissionNumber: String,
        classId: Int,
        subjectId: Int,
        session: String,
        term: String,
        testScore: Float,
        examScore: Float,
        teacherRemark: String = "",
        principalRemark: String = ""
    ) {
        val schoolId = _selectedSchoolId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            // Check if record already exists, if so update it, else insert
            val existingList = repository.getSpecificResultsList(admissionNumber, classId, subjectId, session, term, schoolId)
            
            // Generate automatic performance remark if teacherRemark empty
            val total = testScore + examScore
            val autoRemark = when {
                total >= 85 -> "Outstanding Academic Performance"
                total >= 70 -> "Excellent Performance"
                total >= 60 -> "Very Good Result"
                total >= 50 -> "Good Performance"
                total >= 45 -> "Fair"
                else -> "Needs Improvement"
            }

            val populatedTeacherRemark = if (teacherRemark.trim().isEmpty()) {
                autoRemark
            } else teacherRemark

            val populatedPrincipalRemark = if (principalRemark.trim().isEmpty()) {
                when {
                    total >= 80 -> "Extremely proud. Keep it up!"
                    total >= 60 -> "Strong performance. Well done."
                    total >= 45 -> "Satisfactory work. You can do better."
                    else -> "Approved. Needs substantial devotion to remedial work."
                }
            } else principalRemark

            if (existingList.size > 1) {
                // Duplicates exist, clear them and insert a clean single one
                repository.deleteSpecificResults(admissionNumber, classId, subjectId, session, term, schoolId)
                repository.insertResultRecord(
                    ResultRecord(
                        admissionNumber = admissionNumber,
                        classId = classId,
                        subjectId = subjectId,
                        session = session,
                        term = term,
                        testScore = testScore,
                        examScore = examScore,
                        teacherRemark = populatedTeacherRemark,
                        principalRemark = populatedPrincipalRemark,
                        schoolId = schoolId
                    )
                )
            } else if (existingList.size == 1) {
                // Update the single existing record
                repository.updateResultRecord(
                    existingList[0].copy(
                        testScore = testScore,
                        examScore = examScore,
                        teacherRemark = populatedTeacherRemark,
                        principalRemark = populatedPrincipalRemark
                    )
                )
            } else {
                // Insert new record
                repository.insertResultRecord(
                    ResultRecord(
                        admissionNumber = admissionNumber,
                        classId = classId,
                        subjectId = subjectId,
                        session = session,
                        term = term,
                        testScore = testScore,
                        examScore = examScore,
                        teacherRemark = populatedTeacherRemark,
                        principalRemark = populatedPrincipalRemark,
                        schoolId = schoolId
                    )
                )
            }
            triggerScopeSync()
        }
    }

    // Update custom remarks for all records of a student for the selected session and term
    fun updateStudentRemarks(
        admissionNumber: String,
        session: String,
        term: String,
        teacherRemark: String,
        principalRemark: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val schoolId = _selectedSchoolId.value ?: return@launch
            val records = repository.getResultsForStudent(admissionNumber, session, term, schoolId).first()
            if (records.isNotEmpty()) {
                val updated = records.map {
                    it.copy(
                        teacherRemark = teacherRemark,
                        principalRemark = principalRemark
                    )
                }
                repository.insertResultRecords(updated)
            }
        }
    }

    // Calculate students scores and positions dynamically
    fun calculateClassRankings(
        classId: Int,
        session: String,
        term: String
    ): Flow<List<StudentCumulativeScore>> {
        val schoolId = _selectedSchoolId.value ?: return flowOf(emptyList())

        // Fetch students and results and combine
        val classStudentsFlow = repository.getStudentsByClass(classId, schoolId)
        val classResultsFlow = repository.getResultsForClass(classId, session, term, schoolId)
        val classesFlow = repository.getClassesBySchool(schoolId)
        val subjectsFlow = repository.getSubjectsBySchool(schoolId)

        return combine(classStudentsFlow, classResultsFlow, classesFlow, subjectsFlow) { students, results, classes, subjects ->
            if (students.isEmpty()) return@combine emptyList()

            val targetClass = classes.find { it.id == classId }
            val allowedSubjectIds = if (targetClass != null) {
                subjects.filter { it.schoolType == targetClass.schoolType }.map { it.id }.toSet()
            } else {
                emptySet()
            }

            val list = students.map { student ->
                val studResults = results.filter { 
                    it.admissionNumber == student.admissionNumber && 
                    allowedSubjectIds.contains(it.subjectId)
                }
                val totalSum = studResults.sumOf { (it.testScore + it.examScore).toDouble() }.toFloat()
                val average = if (studResults.isNotEmpty()) totalSum / studResults.size else 0f
                StudentCumulativeScore(
                    student = student,
                    totalScore = totalSum,
                    averageScore = average,
                    subjectCount = studResults.size
                )
            }

            // Sort descending by total score to calculate positions
            val sorted = list.sortedByDescending { it.totalScore }
            sorted.mapIndexed { index, cumulativeScore ->
                val positionSuffix = getPositionSuffix(index + 1)
                cumulativeScore.copy(positionString = positionSuffix, positionInt = index + 1)
            }
        }
    }

    // Helper suffix for positions like "1st", "2nd", "3rd"
    fun getPositionSuffix(index: Int): String {
        if (index <= 0) return "-"
        val lastDigit = index % 10
        val lastTwoDigit = index % 100
        return if (lastTwoDigit in 11..13) {
            "${index}th"
        } else {
            when (lastDigit) {
                1 -> "${index}st"
                2 -> "${index}nd"
                3 -> "${index}rd"
                else -> "${index}th"
            }
        }
    }

    fun getAllResultsForStudent(admissionNumber: String, schoolId: Int): Flow<List<ResultRecord>> {
        return repository.getAllResultsForStudent(admissionNumber, schoolId)
    }

    // --- MANAGE GRADINGS ---
    fun saveGradeBoundary(boundary: GradeBoundary) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateGradeBoundary(boundary)
        }
    }

    // --- MANAGE ACTIVATION CODES ---
    fun generateActivationCode(durationMonths: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val allowedChars = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
            val segmentLength = 4
            val segmentsCount = 3
            val builder = StringBuilder()
            val random = java.util.Random()
            for (i in 0 until segmentsCount) {
                if (i > 0) builder.append("-")
                for (j in 0 until segmentLength) {
                    val index = random.nextInt(allowedChars.length)
                    builder.append(allowedChars[index])
                }
            }
            val codeStr = builder.toString()
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
            val currentDateStr = sdf.format(java.util.Date())
            
            val activationCode = ActivationCode(
                code = codeStr,
                durationMonths = durationMonths,
                isUsed = false,
                usedBySchoolName = "",
                generatedAt = currentDateStr
            )
            repository.insertActivationCode(activationCode)
            CloudSyncManager.pushSingleActivationCode(activationCode)
        }
    }

    fun redeemActivationCodeForSchool(codeStr: String, schoolId: Int, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            val codeRecord = repository.getActivationCode(codeStr.trim().uppercase())
            val school = allSchools.value.find { it.id == schoolId }
            if (codeRecord == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Invalid code entered. Please verify.")
                }
                return@launch
            }
            if (codeRecord.isUsed) {
                withContext(Dispatchers.Main) {
                    onResult(false, "This code has already been used by ${codeRecord.usedBySchoolName}.")
                }
                return@launch
            }
            if (school == null) {
                withContext(Dispatchers.Main) {
                    onResult(false, "Selected school was not found.")
                }
                return@launch
            }

            val currentExpiry = school.subscriptionExpiry
            val extendedExpiryDate = extendExpiryByMonths(currentExpiry, codeRecord.durationMonths)
            
            // Update school
            val updatedSchool = school.copy(
                subscriptionExpiry = extendedExpiryDate, 
                isActive = true,
                licenceKey = codeStr.trim().uppercase()
            )
            repository.updateSchool(updatedSchool)
            
            // Mark code as used
            val updatedCode = codeRecord.copy(
                isUsed = true, 
                usedBySchoolName = school.name
            )
            repository.updateActivationCode(updatedCode)
            
            CloudSyncManager.pushSingleSchoolProfileOnly(updatedSchool)
            CloudSyncManager.pushSingleActivationCode(updatedCode)

            withContext(Dispatchers.Main) {
                onResult(true, "Successfully activated ${codeRecord.durationMonths} months for ${school.name}!")
            }
        }
    }

    private fun extendExpiryByMonths(dateStr: String, months: Int): String {
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val expiryDate = sdf.parse(dateStr) ?: java.util.Date()
            val calendar = java.util.Calendar.getInstance()
            calendar.time = expiryDate
            calendar.add(java.util.Calendar.MONTH, months)
            sdf.format(calendar.time)
        } catch (e: Exception) {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.MONTH, months)
            sdf.format(calendar.time)
        }
    }

    // Generate local A4 report card directly and return file
    fun downloadReportCard(
        context: Context,
        student: Student,
        schoolClass: SchoolClass,
        results: List<ResultRecord>,
        subjects: List<Subject>,
        cumulativeScores: List<StudentCumulativeScore>
    ): File? {
        val studentSummary = cumulativeScores.find { it.student.admissionNumber == student.admissionNumber }
        val positionStr = studentSummary?.positionString ?: "1st"
        val totalCount = cumulativeScores.size
        val totalScore = studentSummary?.totalScore ?: 0f
        val avgScore = studentSummary?.averageScore ?: 0f

        val activeSchool = currentSchool.value ?: return null

        return PdfGenerator.generateReportCardPdf(
            context = context,
            school = activeSchool,
            student = student,
            className = schoolClass.name,
            results = results,
            subjects = subjects,
            gradeBoundaries = gradeBoundaries.value,
            positionString = positionStr,
            totalClassStudents = totalCount,
            totalScore = totalScore,
            averageScore = avgScore
        )
    }
}

data class StudentCumulativeScore(
    val student: Student,
    val totalScore: Float,
    val averageScore: Float,
    val subjectCount: Int,
    val positionString: String = "",
    val positionInt: Int = 0
)
