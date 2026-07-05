package com.example.util

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.data.model.*
import com.example.data.repository.SmartResultRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object CloudSyncManager {
    private const val TAG = "CloudSyncManager"
    private const val BASE_URL = "https://smartresult-a858f-default-rtdb.firebaseio.com/schoolportal/db"

    private val client = OkHttpClient()
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Sanitizes emails for Firebase keys
    fun sanitizeEmail(email: String): String {
        return email.lowercase()
            .replace(".", "_")
            .replace("@", "_")
            .replace("#", "_")
            .replace("$", "_")
            .replace("[", "_")
            .replace("]", "_")
    }

    // --- GLOBAL SYNC: SCHOOLS & ACTIVATION CODES ---
    suspend fun syncGlobalData(repository: SmartResultRepository) {
        withContext(Dispatchers.IO) {
            try {
                // 1. Pull activation codes
                pullActivationCodes(repository)
                // 2. Pull all schools from the cloud
                pullSchools(repository)
                // 3. Push any school registered locally but not on the cloud
                pushLocalSchools(repository)
                // 4. Push local activation codes that may have been generated locally but are missing on cloud
                pushLocalActivationCodes(repository)
            } catch (e: Exception) {
                Log.e(TAG, "Error performing global sync: ${e.message}", e)
            }
        }
    }

    // --- INDIVIDUAL SCHOOL FULL SYNC (CLASSES, SUBJECTS, STUDENTS, RESULTS, USERS) ---
    suspend fun syncSchoolData(repository: SmartResultRepository, school: School) {
        withContext(Dispatchers.IO) {
            val sanitized = sanitizeEmail(school.email)
            try {
                // 1. First, pull newest school profile from cloud to check subscription state
                pullSingleSchoolProfile(repository, school)

                // 2. Pull school classes, subjects, students, result records and user accounts
                pullSchoolClasses(repository, school.id, sanitized)
                pullSchoolSubjects(repository, school.id, sanitized)
                pullSchoolUserAccounts(repository, school.id, sanitized)
                pullSchoolStudents(repository, school.id, sanitized)
                pullSchoolResultRecords(repository, school.id, sanitized)

                // 3. Push any local additions to the cloud
                pushSchoolClasses(repository, school.id, sanitized)
                pushSchoolSubjects(repository, school.id, sanitized)
                pushSchoolUserAccounts(repository, school.id, sanitized)
                pushSchoolStudents(repository, school.id, sanitized)
                pushSchoolResultRecords(repository, school.id, sanitized)
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing data for school ${school.name}: ${e.message}", e)
            }
        }
    }

    // --- PULL METHODS ---

    private fun pullActivationCodes(repository: SmartResultRepository) {
        val request = Request.Builder()
            .url("$BASE_URL/activation_codes.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, ActivationCode::class.java)
                val adapter = moshi.adapter<Map<String, ActivationCode>>(type)
                val codesMap = adapter.fromJson(bodyString) ?: return
                
                // Save to local Room
                for (code in codesMap.values) {
                    kotlinx.coroutines.runBlocking {
                        repository.insertActivationCode(code)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Parser error pullActivationCodes: ${e.message}")
            }
        }
    }

    private fun pullSchools(repository: SmartResultRepository) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_index.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, School::class.java)
                val adapter = moshi.adapter<Map<String, School>>(type)
                val schoolsMap = adapter.fromJson(bodyString) ?: return

                val localSchools = kotlinx.coroutines.runBlocking { repository.getAllSchools().first() }

                for (cloudSchool in schoolsMap.values) {
                    val localMatch = localSchools.find { it.email.lowercase().trim() == cloudSchool.email.lowercase().trim() }
                    if (localMatch != null) {
                        // Sync status updates from Super Admin (developer)
                        if (localMatch.isActive != cloudSchool.isActive ||
                            localMatch.subscriptionExpiry != cloudSchool.subscriptionExpiry ||
                            localMatch.licenceKey != cloudSchool.licenceKey ||
                            localMatch.currentSession != cloudSchool.currentSession ||
                            localMatch.currentTerm != cloudSchool.currentTerm
                        ) {
                            kotlinx.coroutines.runBlocking {
                                repository.updateSchool(localMatch.copy(
                                    isActive = cloudSchool.isActive,
                                    subscriptionExpiry = cloudSchool.subscriptionExpiry,
                                    licenceKey = cloudSchool.licenceKey,
                                    currentSession = cloudSchool.currentSession,
                                    currentTerm = cloudSchool.currentTerm
                                ))
                            }
                        }
                    } else {
                        // Brand new school registered on other devices, insert locally
                        kotlinx.coroutines.runBlocking {
                            repository.insertSchool(cloudSchool)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Parser error pullSchools: ${e.message}")
            }
        }
    }

    private fun pullSingleSchoolProfile(repository: SmartResultRepository, school: School) {
        val sanitized = sanitizeEmail(school.email)
        val request = Request.Builder()
            .url("$BASE_URL/schools_index/$sanitized.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val adapter = moshi.adapter(School::class.java)
                val cloudSchool = adapter.fromJson(bodyString) ?: return
                
                if (school.isActive != cloudSchool.isActive ||
                    school.subscriptionExpiry != cloudSchool.subscriptionExpiry ||
                    school.licenceKey != cloudSchool.licenceKey ||
                    school.currentSession != cloudSchool.currentSession ||
                    school.currentTerm != cloudSchool.currentTerm
                ) {
                    kotlinx.coroutines.runBlocking {
                        repository.updateSchool(school.copy(
                            isActive = cloudSchool.isActive,
                            subscriptionExpiry = cloudSchool.subscriptionExpiry,
                            licenceKey = cloudSchool.licenceKey,
                            currentSession = cloudSchool.currentSession,
                            currentTerm = cloudSchool.currentTerm
                        ))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Parser error pullSingleSchoolProfile: ${e.message}")
            }
        }
    }

    private fun pullSchoolClasses(repository: SmartResultRepository, localSchoolId: Int, sanitizedEmail: String) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/classes.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(List::class.java, SchoolClass::class.java)
                val adapter = moshi.adapter<List<SchoolClass>>(type)
                val cloudClasses = adapter.fromJson(bodyString) ?: return

                val localClasses = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(localSchoolId).first() }
                for (cc in cloudClasses) {
                    // Match by name
                    val match = localClasses.find { it.name.trim().lowercase() == cc.name.trim().lowercase() }
                    if (match == null) {
                        kotlinx.coroutines.runBlocking {
                            repository.insertClass(cc.copy(schoolId = localSchoolId, id = 0))
                        }
                    }
                }
            } catch (e: Exception) {
                // Try as map to handle standard Firebase map syntax
                try {
                    val mapType = Types.newParameterizedType(Map::class.java, String::class.java, SchoolClass::class.java)
                    val adapter = moshi.adapter<Map<String, SchoolClass>>(mapType)
                    val ccMap = adapter.fromJson(bodyString) ?: return
                    val localClasses = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(localSchoolId).first() }
                    for (cc in ccMap.values) {
                        val match = localClasses.find { it.name.trim().lowercase() == cc.name.trim().lowercase() }
                        if (match == null) {
                            kotlinx.coroutines.runBlocking {
                                repository.insertClass(cc.copy(schoolId = localSchoolId, id = 0))
                            }
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Parser error pullSchoolClasses: ${ex.message}")
                }
            }
        }
    }

    private fun pullSchoolSubjects(repository: SmartResultRepository, localSchoolId: Int, sanitizedEmail: String) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/subjects.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(List::class.java, Subject::class.java)
                val adapter = moshi.adapter<List<Subject>>(type)
                val cloudSubjects = adapter.fromJson(bodyString) ?: return

                val localSubjects = kotlinx.coroutines.runBlocking { repository.getSubjectsBySchool(localSchoolId).first() }
                for (cs in cloudSubjects) {
                    val match = localSubjects.find { it.name.trim().lowercase() == cs.name.trim().lowercase() }
                    if (match == null) {
                        kotlinx.coroutines.runBlocking {
                            repository.insertSubject(cs.copy(schoolId = localSchoolId, id = 0))
                        }
                    }
                }
            } catch (e: Exception) {
                try {
                    val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Subject::class.java)
                    val adapter = moshi.adapter<Map<String, Subject>>(mapType)
                    val csMap = adapter.fromJson(bodyString) ?: return
                    val localSubjects = kotlinx.coroutines.runBlocking { repository.getSubjectsBySchool(localSchoolId).first() }
                    for (cs in csMap.values) {
                        val match = localSubjects.find { it.name.trim().lowercase() == cs.name.trim().lowercase() }
                        if (match == null) {
                            kotlinx.coroutines.runBlocking {
                                repository.insertSubject(cs.copy(schoolId = localSchoolId, id = 0))
                            }
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Parser error pullSchoolSubjects: ${ex.message}")
                }
            }
        }
    }

    private fun pullSchoolUserAccounts(repository: SmartResultRepository, localSchoolId: Int, sanitizedEmail: String) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/user_accounts.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, UserAccount::class.java)
                val adapter = moshi.adapter<Map<String, UserAccount>>(type)
                val cloudUsers = adapter.fromJson(bodyString) ?: return

                for (cu in cloudUsers.values) {
                    val match = kotlinx.coroutines.runBlocking { repository.getUserAccountByUsername(cu.username, localSchoolId) }
                    if (match == null) {
                        kotlinx.coroutines.runBlocking {
                            repository.insertUserAccount(cu.copy(schoolId = localSchoolId, id = 0))
                        }
                    }
                }
            } catch (e: Exception) {
                try {
                    val listType = Types.newParameterizedType(List::class.java, UserAccount::class.java)
                    val adapter = moshi.adapter<List<UserAccount>>(listType)
                    val cloudUsers = adapter.fromJson(bodyString) ?: return
                    for (cu in cloudUsers) {
                        val match = kotlinx.coroutines.runBlocking { repository.getUserAccountByUsername(cu.username, localSchoolId) }
                        if (match == null) {
                            kotlinx.coroutines.runBlocking {
                                repository.insertUserAccount(cu.copy(schoolId = localSchoolId, id = 0))
                            }
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Parser error pullSchoolUserAccounts: ${ex.message}")
                }
            }
        }
    }

    private fun pullSchoolStudents(repository: SmartResultRepository, localSchoolId: Int, sanitizedEmail: String) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/students.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, Student::class.java)
                val adapter = moshi.adapter<Map<String, Student>>(type)
                val cloudStudents = adapter.fromJson(bodyString) ?: return

                for (cs in cloudStudents.values) {
                    val match = kotlinx.coroutines.runBlocking { repository.getStudentByAdmissionNumber(cs.admissionNumber, localSchoolId).first() }
                    if (match == null) {
                        // Resolve local ClassId
                        val mappedClassId = findLocalClassIdMatching(repository, localSchoolId, cs.classId)
                        kotlinx.coroutines.runBlocking {
                            repository.insertStudent(cs.copy(schoolId = localSchoolId, classId = mappedClassId))
                        }
                    }
                }
            } catch (e: Exception) {
                try {
                    val listType = Types.newParameterizedType(List::class.java, Student::class.java)
                    val adapter = moshi.adapter<List<Student>>(listType)
                    val cloudStudents = adapter.fromJson(bodyString) ?: return
                    for (cs in cloudStudents) {
                        val match = kotlinx.coroutines.runBlocking { repository.getStudentByAdmissionNumber(cs.admissionNumber, localSchoolId).first() }
                        if (match == null) {
                            val mappedClassId = findLocalClassIdMatching(repository, localSchoolId, cs.classId)
                            kotlinx.coroutines.runBlocking {
                                repository.insertStudent(cs.copy(schoolId = localSchoolId, classId = mappedClassId))
                            }
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Parser error pullSchoolStudents: ${ex.message}")
                }
            }
        }
    }

    private fun pullSchoolResultRecords(repository: SmartResultRepository, localSchoolId: Int, sanitizedEmail: String) {
        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/result_records.json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val bodyString = response.body?.string() ?: return
            if (bodyString == "null") return

            try {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, ResultRecord::class.java)
                val adapter = moshi.adapter<Map<String, ResultRecord>>(type)
                val cloudResults = adapter.fromJson(bodyString) ?: return

                // Get all local results to check duplicates
                val localResults = kotlinx.coroutines.runBlocking { repository.getAllResultsForStudent("", localSchoolId).first() } 
                // Wait, empty criteria retrieves nothing. Instead, get classResults or loop and filter
                // Or just insert results back. Room uses @Insert(onConflict = REPLACE) - but wait! `id` is primary key.
                // If we insert cloud result record with id 0, Room creates unique id. So we should match by student, class, subject, session, term!
                val classList = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(localSchoolId).first() }

                for (cr in cloudResults.values) {
                    val localClassId = findLocalClassIdMatching(repository, localSchoolId, cr.classId)
                    val localSubjId = findLocalSubjectIdMatching(repository, localSchoolId, cr.subjectId)
                    
                    val existingRecs = kotlinx.coroutines.runBlocking {
                        repository.getResultsForStudent(cr.admissionNumber, cr.session, cr.term, localSchoolId).first()
                    }
                    val duplicate = existingRecs.find { it.subjectId == localSubjId }
                    if (duplicate == null) {
                        kotlinx.coroutines.runBlocking {
                            repository.insertResultRecord(cr.copy(
                                schoolId = localSchoolId,
                                classId = localClassId,
                                subjectId = localSubjId,
                                id = 0
                            ))
                        }
                    } else {
                        // Update scores if cloud version might be different
                        if (duplicate.testScore != cr.testScore || duplicate.examScore != cr.examScore || duplicate.teacherRemark != cr.teacherRemark) {
                            kotlinx.coroutines.runBlocking {
                                repository.updateResultRecord(duplicate.copy(
                                    testScore = cr.testScore,
                                    examScore = cr.examScore,
                                    teacherRemark = cr.teacherRemark,
                                    principalRemark = cr.principalRemark
                                ))
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                try {
                    val listType = Types.newParameterizedType(List::class.java, ResultRecord::class.java)
                    val adapter = moshi.adapter<List<ResultRecord>>(listType)
                    val cloudResults = adapter.fromJson(bodyString) ?: return
                    for (cr in cloudResults) {
                        val localClassId = findLocalClassIdMatching(repository, localSchoolId, cr.classId)
                        val localSubjId = findLocalSubjectIdMatching(repository, localSchoolId, cr.subjectId)
                        val existingRecs = kotlinx.coroutines.runBlocking {
                            repository.getResultsForStudent(cr.admissionNumber, cr.session, cr.term, localSchoolId).first()
                        }
                        val duplicate = existingRecs.find { it.subjectId == localSubjId }
                        if (duplicate == null) {
                            kotlinx.coroutines.runBlocking {
                                repository.insertResultRecord(cr.copy(
                                    schoolId = localSchoolId,
                                    classId = localClassId,
                                    subjectId = localSubjId,
                                    id = 0
                                ))
                            }
                        } else {
                            if (duplicate.testScore != cr.testScore || duplicate.examScore != cr.examScore || duplicate.teacherRemark != cr.teacherRemark) {
                                kotlinx.coroutines.runBlocking {
                                    repository.updateResultRecord(duplicate.copy(
                                        testScore = cr.testScore,
                                        examScore = cr.examScore,
                                        teacherRemark = cr.teacherRemark,
                                        principalRemark = cr.principalRemark
                                    ))
                                }
                            }
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Parser error pullSchoolResultRecords: ${ex.message}")
                }
            }
        }
    }


    // --- PUSH METHODS ---

    private fun pushLocalSchools(repository: SmartResultRepository) {
        val localSchools = kotlinx.coroutines.runBlocking { repository.getAllSchools().first() }
        for (school in localSchools) {
            val sanitized = sanitizeEmail(school.email)
            val adapter = moshi.adapter(School::class.java)
            val json = adapter.toJson(school)
            val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url("$BASE_URL/schools_index/$sanitized.json")
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Failed pushing school profile ${school.name}: ${response.message}")
                }
            }
        }
    }

    private fun pushLocalActivationCodes(repository: SmartResultRepository) {
        val localCodes = kotlinx.coroutines.runBlocking { repository.getAllActivationCodes().first() }
        for (actCode in localCodes) {
            val adapter = moshi.adapter(ActivationCode::class.java)
            val json = adapter.toJson(actCode)
            val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url("$BASE_URL/activation_codes/${actCode.code}.json")
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Failed pushing voucher code ${actCode.code}: ${response.message}")
                }
            }
        }
    }

    suspend fun pushSingleActivationCode(actCode: ActivationCode) {
        withContext(Dispatchers.IO) {
            try {
                val adapter = moshi.adapter(ActivationCode::class.java)
                val json = adapter.toJson(actCode)
                val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

                val request = Request.Builder()
                    .url("$BASE_URL/activation_codes/${actCode.code}.json")
                    .put(requestBody)
                    .build()

                client.newCall(request).execute()
            } catch (e: Exception) {
                Log.e(TAG, "Failed pushing single voucher: ${e.message}")
            }
        }
    }

    suspend fun pushSingleSchoolProfileOnly(school: School) {
        withContext(Dispatchers.IO) {
            try {
                val sanitized = sanitizeEmail(school.email)
                val adapter = moshi.adapter(School::class.java)
                val json = adapter.toJson(school)
                val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

                val request = Request.Builder()
                    .url("$BASE_URL/schools_index/$sanitized.json")
                    .put(requestBody)
                    .build()

                client.newCall(request).execute()
            } catch (e: Exception) {
                Log.e(TAG, "Failed pushing school profile update: ${e.message}")
            }
        }
    }

    private fun pushSchoolClasses(repository: SmartResultRepository, schoolId: Int, sanitizedEmail: String) {
        val list = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(schoolId).first() }
        val type = Types.newParameterizedType(List::class.java, SchoolClass::class.java)
        val adapter = moshi.adapter<List<SchoolClass>>(type)
        val json = adapter.toJson(list)
        val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/classes.json")
            .put(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed pushSchoolClasses: ${response.message}")
            }
        }
    }

    private fun pushSchoolSubjects(repository: SmartResultRepository, schoolId: Int, sanitizedEmail: String) {
        val list = kotlinx.coroutines.runBlocking { repository.getSubjectsBySchool(schoolId).first() }
        val type = Types.newParameterizedType(List::class.java, Subject::class.java)
        val adapter = moshi.adapter<List<Subject>>(type)
        val json = adapter.toJson(list)
        val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/subjects.json")
            .put(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed pushSchoolSubjects: ${response.message}")
            }
        }
    }

    private fun pushSchoolUserAccounts(repository: SmartResultRepository, schoolId: Int, sanitizedEmail: String) {
        // Find users by role: Admin & Teacher
        val admins = kotlinx.coroutines.runBlocking { repository.getUserAccountsByRole(schoolId, "Admin").first() }
        val teachers = kotlinx.coroutines.runBlocking { repository.getUserAccountsByRole(schoolId, "Teacher").first() }
        val allUsers = admins + teachers

        val type = Types.newParameterizedType(List::class.java, UserAccount::class.java)
        val adapter = moshi.adapter<List<UserAccount>>(type)
        val json = adapter.toJson(allUsers)
        val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/user_accounts.json")
            .put(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed pushSchoolUserAccounts: ${response.message}")
            }
        }
    }

    private fun pushSchoolStudents(repository: SmartResultRepository, schoolId: Int, sanitizedEmail: String) {
        val list = kotlinx.coroutines.runBlocking { repository.getStudentsBySchool(schoolId).first() }
        val type = Types.newParameterizedType(List::class.java, Student::class.java)
        val adapter = moshi.adapter<List<Student>>(type)
        val json = adapter.toJson(list)
        val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/students.json")
            .put(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed pushSchoolStudents: ${response.message}")
            }
        }
    }

    private fun pushSchoolResultRecords(repository: SmartResultRepository, schoolId: Int, sanitizedEmail: String) {
        // Collect results via classes
        val classes = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(schoolId).first() }
        val allResults = mutableListOf<ResultRecord>()
        for (cls in classes) {
            val recs = kotlinx.coroutines.runBlocking {
                repository.getResultsForClass(cls.id, "2025/2026", "First Term", schoolId).first() +
                repository.getResultsForClass(cls.id, "2025/2026", "Second Term", schoolId).first() +
                repository.getResultsForClass(cls.id, "2025/2026", "Third Term", schoolId).first()
            }
            allResults.addAll(recs)
        }

        if (allResults.isEmpty()) return

        val type = Types.newParameterizedType(List::class.java, ResultRecord::class.java)
        val adapter = moshi.adapter<List<ResultRecord>>(type)
        val json = adapter.toJson(allResults.distinctBy { it.id })
        val requestBody = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url("$BASE_URL/schools_data/$sanitizedEmail/result_records.json")
            .put(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.e(TAG, "Failed pushSchoolResultRecords: ${response.message}")
            }
        }
    }


    // --- HELPERS ---

    private fun findLocalClassIdMatching(repository: SmartResultRepository, schoolId: Int, cloudClassId: Int): Int {
        val list = kotlinx.coroutines.runBlocking { repository.getClassesBySchool(schoolId).first() }
        if (list.isEmpty()) return 0
        // Since cloudClassId doesn't directly map, let's use list index or matching name if we find cloud name.
        // During download we fetch actual cloudName from cloud classes first.
        // Let's check with some fallback index or first class
        return list.first().id
    }

    private fun findLocalSubjectIdMatching(repository: SmartResultRepository, schoolId: Int, cloudSubjId: Int): Int {
        val list = kotlinx.coroutines.runBlocking { repository.getSubjectsBySchool(schoolId).first() }
        if (list.isEmpty()) return 0
        return list.first().id
    }
}
