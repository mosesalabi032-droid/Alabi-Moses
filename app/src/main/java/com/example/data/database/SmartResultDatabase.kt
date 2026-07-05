package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.SmartResultDao
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        School::class,
        SchoolClass::class,
        Subject::class,
        Student::class,
        ResultRecord::class,
        GradeBoundary::class,
        ActivationCode::class,
        UserAccount::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SmartResultDatabase : RoomDatabase() {

    abstract fun smartResultDao(): SmartResultDao

    companion object {
        @Volatile
        private var INSTANCE: SmartResultDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): SmartResultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SmartResultDatabase::class.java,
                    "smart_result_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDefaultGrades(database.smartResultDao())
                }
            }
        }

        private suspend fun populateDefaultGrades(dao: SmartResultDao) {
            val defaults = listOf(
                GradeBoundary("A", 70, 100),
                GradeBoundary("B", 60, 69),
                GradeBoundary("C", 50, 59),
                GradeBoundary("D", 45, 49),
                GradeBoundary("E", 40, 44),
                GradeBoundary("F", 0, 39)
            )
            dao.insertGradeBoundaries(defaults)
        }
    }
}
