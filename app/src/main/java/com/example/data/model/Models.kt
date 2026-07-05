package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class School(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val address: String,
    val phone: String,
    val email: String,
    val schoolType: String, // "Primary", "Secondary", or "Both"
    val logoPath: String = "", // Stores simulated custom logo path or avatar name
    val currentSession: String = "2025/2026",
    val currentTerm: String = "First Term",
    val isActive: Boolean = true,
    val subscriptionExpiry: String = "2027-06-06",
    val licenceKey: String = "" // Generated licence key acts as passcode
)

@Entity(tableName = "classes")
data class SchoolClass(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val schoolId: Int,
    val schoolType: String // "Primary" or "Secondary"
)

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val schoolId: Int,
    val schoolType: String // "Primary" or "Secondary"
)

@Entity(tableName = "students")
data class Student(
    @PrimaryKey val admissionNumber: String, // Unique across school system
    val fullName: String,
    val gender: String, // "Male", "Female", "Other"
    val dateOfBirth: String,
    val passportPhoto: String = "", // Simulated avatar photo path/name
    val classId: Int, // Refers to SchoolClass.id
    val parentName: String,
    val parentPhone: String,
    val schoolId: Int
)

@Entity(tableName = "result_records")
data class ResultRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val admissionNumber: String, // Refers to Student.admissionNumber
    val classId: Int, // Refers to SchoolClass.id
    val subjectId: Int, // Refers to Subject.id
    val session: String, // e.g. "2025/2026"
    val term: String, // "First Term", "Second Term", "Third Term"
    val testScore: Float, // Max 40
    val examScore: Float, // Max 60
    val teacherRemark: String = "",
    val principalRemark: String = "",
    val schoolId: Int
)

@Entity(tableName = "grade_boundaries")
data class GradeBoundary(
    @PrimaryKey val grade: String, // "A", "B", "C", "D", "E", "F"
    val minScore: Int,
    val maxScore: Int
)

@Entity(tableName = "activation_codes")
data class ActivationCode(
    @PrimaryKey val code: String, // E.g., XVK8-L9P1-Q6WR
    val durationMonths: Int, // 1, 3, 6, 12
    val isUsed: Boolean = false,
    val usedBySchoolName: String = "",
    val generatedAt: String // Date format representing generation time
)

@Entity(tableName = "user_accounts")
data class UserAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val passwordPlain: String,
    val role: String, // "Admin" or "Teacher"
    val assignedClassId: Int?, // Optional pre-assigned class ID, or null
    val schoolId: Int
)

