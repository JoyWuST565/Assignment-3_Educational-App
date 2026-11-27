package edu.jcu.strata.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PreferenceRow::class, CatalogRow::class, RoundRow::class, QuestionRow::class],
    version = 1,
    exportSchema = true
)
abstract class StrataDatabase : RoomDatabase() {
    abstract fun labDao(): LabDao
}
