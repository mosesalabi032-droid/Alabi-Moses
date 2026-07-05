package com.example.data.dao

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartResultDao {

    // --- SCHOOLS ---
    @Query("SELECT * FROM schools WHERE id = :id LIMIT 1")
    fun getSchoolById(id: Int): Flow<School?>

    @Query("SELECT * FROM schools")
    fun getAllSchools(): Flow<List<School>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchool(school: School): Long

    @Update
    suspend fun updateSchool(school: School)

    // --- CLASSES ---
    @Query("SELECT * FROM classes WHERE schoolId = :schoolId ORDER BY name ASC")
    fun getClassesBySchool(schoolId: Int): Flow<List<SchoolClass>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(schoolClass: SchoolClass): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<SchoolClass>)

    @Update
    suspend fun updateClass(schoolClass: SchoolClass)

    @Delete
    suspend fun deleteClass(schoolClass: SchoolClass)

    // --- SUBJECTS ---
    @Query("SELECT * FROM subjects WHERE schoolId = :schoolId ORDER BY name ASC")
    fun getSubjectsBySchool(schoolId: Int): Flow<List<Subject>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: Subject): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<Subject>)

    @Update
    suspend fun updateSubject(subject: Subject)

    @Delete
    suspend fun deleteSubject(subject: Subject)

    // --- STUDENTS ---
    @Query("SELECT * FROM students WHERE schoolId = :schoolId ORDER BY fullName ASC")
    fun getStudentsBySchool(schoolId: Int): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE classId = :classId AND schoolId = :schoolId ORDER BY fullName ASC")
    fun getStudentsByClass(classId: Int, schoolId: Int): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE admissionNumber = :admNo AND schoolId = :schoolId LIMIT 1")
    fun getStudentByAdmissionNumber(admNo: String, schoolId: Int): Flow<Student?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("SELECT * FROM students WHERE schoolId = :schoolId AND (fullName LIKE :query OR admissionNumber LIKE :query)")
    fun searchStudents(query: String, schoolId: Int): Flow<List<Student>>

    // --- RESULTS ---
    @Query("SELECT * FROM result_records WHERE schoolId = :schoolId AND classId = :classId AND session = :session AND term = :term")
    fun getResultsForClass(classId: Int, session: String, term: String, schoolId: Int): Flow<List<ResultRecord>>

    @Query("SELECT * FROM result_records WHERE schoolId = :schoolId AND admissionNumber = :admissionNumber AND session = :session AND term = :term")
    fun getResultsForStudent(admissionNumber: String, session: String, term: String, schoolId: Int): Flow<List<ResultRecord>>

    @Query("SELECT * FROM result_records WHERE schoolId = :schoolId AND admissionNumber = :admissionNumber")
    fun getAllResultsForStudent(admissionNumber: String, schoolId: Int): Flow<List<ResultRecord>>

    @Query("SELECT * FROM result_records WHERE schoolId = :schoolId AND admissionNumber = :admissionNumber AND classId = :classId AND subjectId = :subjectId AND session = :session AND term = :term")
    suspend fun getSpecificResultsList(admissionNumber: String, classId: Int, subjectId: Int, session: String, term: String, schoolId: Int): List<ResultRecord>

    @Query("DELETE FROM result_records WHERE schoolId = :schoolId AND admissionNumber = :admissionNumber AND classId = :classId AND subjectId = :subjectId AND session = :session AND term = :term")
    suspend fun deleteSpecificResults(admissionNumber: String, classId: Int, subjectId: Int, session: String, term: String, schoolId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResultRecord(record: ResultRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResultRecords(records: List<ResultRecord>)

    @Update
    suspend fun updateResultRecord(record: ResultRecord)

    @Delete
    suspend fun deleteResultRecord(record: ResultRecord)

    @Query("DELETE FROM result_records WHERE admissionNumber = :admissionNumber")
    suspend fun deleteResultsByStudent(admissionNumber: String)

    // --- GRADINGS ---
    @Query("SELECT * FROM grade_boundaries ORDER BY minScore DESC")
    fun getGradeBoundaries(): Flow<List<GradeBoundary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGradeBoundaries(boundaries: List<GradeBoundary>)

    @Update
    suspend fun updateGradeBoundary(boundary: GradeBoundary)

    // --- ACTIVATION CODES ---
    @Query("SELECT * FROM activation_codes ORDER BY generatedAt DESC")
    fun getAllActivationCodes(): Flow<List<ActivationCode>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivationCode(code: ActivationCode)

    @Update
    suspend fun updateActivationCode(code: ActivationCode)

    @Query("SELECT * FROM activation_codes WHERE code = :code LIMIT 1")
    suspend fun getActivationCode(code: String): ActivationCode?

    // --- USER ACCOUNTS ---
    @Query("SELECT * FROM user_accounts WHERE schoolId = :schoolId AND role = :role")
    fun getUserAccountsByRole(schoolId: Int, role: String): Flow<List<UserAccount>>

    @Query("SELECT * FROM user_accounts WHERE username = :username AND passwordPlain = :password AND schoolId = :schoolId LIMIT 1")
    suspend fun authenticateUser(username: String, password: String, schoolId: Int): UserAccount?

    @Query("SELECT * FROM user_accounts WHERE username = :username AND schoolId = :schoolId LIMIT 1")
    suspend fun getUserAccountByUsername(username: String, schoolId: Int): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserAccount(userAccount: UserAccount): Long

    @Update
    suspend fun updateUserAccount(userAccount: UserAccount)

    @Delete
    suspend fun deleteUserAccount(userAccount: UserAccount)
}
