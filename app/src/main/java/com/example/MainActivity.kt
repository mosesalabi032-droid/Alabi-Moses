package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SmartResultViewModel

class MainActivity : ComponentActivity() {
    
    private val viewModel: SmartResultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Support full screen bleed layouts with edge to edge and proper inset styling
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                // Active session/tenant checks
                val schools by viewModel.allSchools.collectAsState()
                val currentSchool by viewModel.currentSchool.collectAsState()
                
                // Active navigation screen state
                var currentScreen by remember { mutableStateOf("home_dashboard") }

                // Retrieve other database elements to pass down
                val classes by viewModel.allClasses.collectAsState()
                val subjects by viewModel.allSubjects.collectAsState()
                val students by viewModel.allStudents.collectAsState()
                val gradeBoundaries by viewModel.gradeBoundaries.collectAsState()

                Surface(modifier = Modifier.fillMaxSize()) {
                    val activeSchool = currentSchool
                    
                    if (currentScreen == "super_admin_login") {
                        SuperAdminLoginScreen(
                            onLoginSuccess = {
                                currentScreen = "super_admin_dashboard"
                            },
                            onGoBack = {
                                currentScreen = "login_screen"
                            }
                        )
                    } else if (currentScreen == "super_admin_dashboard") {
                        SuperAdminScreen(
                            viewModel = viewModel,
                            schools = schools,
                            onGoBack = {
                                currentScreen = "super_admin_login"
                            }
                        )
                    } else if (activeSchool == null) {
                        // Switch back dashboard context if user logged out
                        LaunchedEffect(currentScreen) {
                            if (currentScreen != "super_admin_dashboard" && currentScreen != "super_admin_login") {
                                currentScreen = "home_dashboard"
                            }
                        }
                        
                        LoginScreen(
                            viewModel = viewModel,
                            schools = schools,
                            onLoginSuccess = {
                                currentScreen = "home_dashboard"
                            },
                            onNavigateToSuperAdmin = {
                                currentScreen = "super_admin_login"
                            }
                        )
                    } else {
                        val currentUserAccount by viewModel.currentUserAccount.collectAsState()
                        if (currentUserAccount == null) {
                            UserLoginScreen(
                                viewModel = viewModel,
                                school = activeSchool,
                                classes = classes,
                                onBackToSchoolSelection = {
                                    viewModel.logout()
                                }
                            )
                        } else {
                            val role = currentUserAccount?.role ?: "Admin"
                            if (role == "Teacher") {
                                TeacherDashboardScreen(
                                    viewModel = viewModel,
                                    school = activeSchool,
                                    classes = classes,
                                    subjects = subjects,
                                    students = students,
                                    boundaries = gradeBoundaries,
                                    onNavigate = { route -> currentScreen = route }
                                )
                            } else {
                                // Main Dashboard structure with state manager transitions
                                when (currentScreen) {
                                    "home_dashboard" -> {
                                        DashboardScreen(
                                            viewModel = viewModel,
                                            school = activeSchool,
                                            classes = classes,
                                            subjects = subjects,
                                            students = students,
                                            boundaries = gradeBoundaries,
                                            onNavigate = { route -> currentScreen = route }
                                        )
                                    }
                                    
                                    "class_manager" -> {
                                        AcademicSetupScreen(
                                            viewModel = viewModel,
                                            classes = classes,
                                            subjects = subjects,
                                            defaultTab = 0,
                                            onGoBack = { currentScreen = "home_dashboard" }
                                        )
                                    }
                                    
                                    "subject_manager" -> {
                                        AcademicSetupScreen(
                                            viewModel = viewModel,
                                            classes = classes,
                                            subjects = subjects,
                                            defaultTab = 1,
                                            onGoBack = { currentScreen = "home_dashboard" }
                                        )
                                    }
                                    
                                    "students_panel", "student_cards" -> {
                                        StudentManagementScreen(
                                            viewModel = viewModel,
                                            students = students,
                                            classes = classes,
                                            onGoBack = { currentScreen = "home_dashboard" }
                                        )
                                    }
                                    
                                    "result_entry" -> {
                                        ResultEntryScreen(
                                            viewModel = viewModel,
                                            classes = classes,
                                            subjects = subjects,
                                            students = students,
                                            boundaries = gradeBoundaries,
                                            onGoBack = { currentScreen = "home_dashboard" }
                                        )
                                    }
                                    
                                    "report_cards_panel" -> {
                                        ReportCardScreen(
                                            viewModel = viewModel,
                                            classes = classes,
                                            subjects = subjects,
                                            students = students,
                                            boundaries = gradeBoundaries,
                                            onGoBack = { currentScreen = "home_dashboard" }
                                        )
                                    }
                                    
                                    else -> {
                                        currentScreen = "home_dashboard"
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
