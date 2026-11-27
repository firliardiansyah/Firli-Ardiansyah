package com.firli.modulku.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        SemesterEntity::class,
        CourseEntity::class,
        ModuleEntity::class,
        NoteEntity::class,
        AssignmentEntity::class,
        BookmarkEntity::class,
        StudyHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ModulKuDatabase : RoomDatabase() {
    abstract fun modulKuDao(): ModulKuDao

    companion object {
        @Volatile
        private var INSTANCE: ModulKuDatabase? = null

        fun getInstance(context: Context): ModulKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ModulKuDatabase::class.java,
                    "modulku_academic_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
