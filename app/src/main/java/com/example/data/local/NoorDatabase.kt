package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DuaEntity::class,
        ReciterEntity::class,
        CatalogRecordingEntity::class,
        ProjectEntity::class,
        TemplateEntity::class,
        ExportRecordEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun duaDao(): DuaDao
    abstract fun reciterDao(): ReciterDao
    abstract fun catalogDao(): CatalogDao
    abstract fun projectDao(): ProjectDao
    abstract fun templateDao(): TemplateDao
    abstract fun exportDao(): ExportDao

    companion object {
        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_al_dua.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
