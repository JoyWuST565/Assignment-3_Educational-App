package edu.jcu.strata

import android.app.Application
import androidx.room.Room
import edu.jcu.strata.data.RoomLabRepository
import edu.jcu.strata.data.StrataDatabase
import edu.jcu.strata.domain.LabRepository

class StrataApplication : Application() {
    val repository: LabRepository by lazy {
        val database = Room.databaseBuilder(this, StrataDatabase::class.java, "strata.db").build()
        RoomLabRepository(database)
    }
}
