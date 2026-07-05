package com.example.data.repository

import com.example.data.dao.SmartResultDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class SmartResultRepository(private val dao: SmartResultDao) {

    // --- SCHOOLS ---
    fun getSchoolById(id: Int): Flow<School?> = dao.getSchoolById(id)
    fun getAllSchools(): Flow<List<School>> = dao.getAllSchools()
    suspend fun insertSchool(school: School): Int = dao.insertSchool(school).toInt()
    suspend fun updateSchool(school: School) = dao.updateSchool(school)

    // --- CLASSES ---
    fun getClassesBySchool(schoolId: Int): Flow<List<SchoolClass>> = dao.getClassesBySchool(schoolId)
    suspend fun insertClass(schoolClass: SchoolClass) = dao.insertClass(schoolClass)
    suspend fun insertClasses(classes: List<SchoolClass>) = dao.insertClasses(classes)
    suspend fun updateClass(schoolClass: SchoolClass) = dao.updateClass(schoolClass)
    suspend fun deleteClass(schoolClass: SchoolClass) = dao.deleteClass(schoolClass)

    // --- SUBJECTS ---
    fun getSubjectsBySchool(schoolId: Int): Flow<List<Subject>> = dao.getSubjectsBySchool(schoolId)
    suspend fun insertSubject(subject: Subject) = dao.insertSubject(subject)
    suspend fun insertSubjects(subjects: List<Subject>) = dao.insertSubjects(subjects)
    suspend fun updateSubject(subject: Subject) = dao.updateSubject(subject)
    suspend fun deleteSubject(subject: Subject) = dao.deleteSubject(subject)

    // --- STUDENTS ---
    fun getStudentsBySchool(schoolId: Int): Flow<List<Student>> = dao.getStudentsBySchool(schoolId)
    fun getStudentsByClass(classId: Int, schoolId: Int): Flow<List<Student>> = dao.getStudentsByClass(classId, schoolId)
    fun getStudentByAdmissionNumber(admNo: String, schoolId: Int): Flow<Student?> = dao.getStudentByAdmissionNumber(admNo, schoolId)
    suspend fun insertStudent(student: Student) = dao.insertStudent(student)
    suspend fun updateStudent(student: Student) = dao.updateStudent(student)
    suspend fun deleteStudent(student: Student) = dao.deleteStudent(student)
    fun searchStudents(query: String, schoolId: Int): Flow<List<Student>> = dao.searchStudents("%$query%", schoolId)

    // --- RESULTS ---
    fun getResultsForClass(classId: Int, session: String, term: String, schoolId: Int): Flow<List<ResultRecord>> =
        dao.getResultsForClass(classId, session, term, schoolId)

    fun getResultsForStudent(admissionNumber: String, session: String, term: String, schoolId: Int): Flow<List<ResultRecord>> =
        dao.getResultsForStudent(admissionNumber, session, term, schoolId)

    fun getAllResultsForStudent(admissionNumber: String, schoolId: Int): Flow<List<ResultRecord>> =
        dao.getAllResultsForStudent(admissionNumber, schoolId)

    suspend fun getSpecificResultsList(admissionNumber: String, classId: Int, subjectId: Int, session: String, term: String, schoolId: Int): List<ResultRecord> =
        dao.getSpecificResultsList(admissionNumber, classId, subjectId, session, term, schoolId)

    suspend fun deleteSpecificResults(admissionNumber: String, classId: Int, subjectId: Int, session: String, term: String, schoolId: Int) =
        dao.deleteSpecificResults(admissionNumber, classId, subjectId, session, term, schoolId)

    suspend fun insertResultRecord(record: ResultRecord) = dao.insertResultRecord(record)
    suspend fun insertResultRecords(records: List<ResultRecord>) = dao.insertResultRecords(records)
    suspend fun updateResultRecord(record: ResultRecord) = dao.updateResultRecord(record)
    suspend fun deleteResultRecord(record: ResultRecord) = dao.deleteResultRecord(record)
    suspend fun deleteResultsByStudent(admissionNumber: String) = dao.deleteResultsByStudent(admissionNumber)

    // --- GRADINGS ---
    fun getGradeBoundaries(): Flow<List<GradeBoundary>> = dao.getGradeBoundaries()
    suspend fun insertGradeBoundaries(boundaries: List<GradeBoundary>) = dao.insertGradeBoundaries(boundaries)
    suspend fun updateGradeBoundary(boundary: GradeBoundary) = dao.updateGradeBoundary(boundary)

    // --- ACTIVATION CODES ---
    fun getAllActivationCodes(): Flow<List<ActivationCode>> = dao.getAllActivationCodes()
    suspend fun insertActivationCode(code: ActivationCode) = dao.insertActivationCode(code)
    suspend fun updateActivationCode(code: ActivationCode) = dao.updateActivationCode(code)
    suspend fun getActivationCode(code: String): ActivationCode? = dao.getActivationCode(code)

    // --- USER ACCOUNTS ---
    fun getUserAccountsByRole(schoolId: Int, role: String): Flow<List<UserAccount>> = dao.getUserAccountsByRole(schoolId, role)
    suspend fun authenticateUser(username: String, password: String, schoolId: Int): UserAccount? = dao.authenticateUser(username, password, schoolId)
    suspend fun getUserAccountByUsername(username: String, schoolId: Int): UserAccount? = dao.getUserAccountByUsername(username, schoolId)
    suspend fun insertUserAccount(userAccount: UserAccount): Int = dao.insertUserAccount(userAccount).toInt()
    suspend fun updateUserAccount(userAccount: UserAccount) = dao.updateUserAccount(userAccount)
    suspend fun deleteUserAccount(userAccount: UserAccount) = dao.deleteUserAccount(userAccount)
}
