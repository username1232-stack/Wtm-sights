package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [SightPreset::class], version = 1, exportSchema = false)
abstract class SightDatabase : RoomDatabase() {
    abstract fun sightDao(): SightDao

    companion object {
        @Volatile
        private var INSTANCE: SightDatabase? = null

        fun getInstance(context: Context): SightDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SightDatabase::class.java,
                    "wtm_sight_presets.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).sightDao().insertAll(BuiltInPresets.defaults())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
