package com.neopulsar.pic2pdf.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.neopulsar.pic2pdf.core.data.database.dao.GeneratedPdfDao
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity

@Database(
    entities = [GeneratedPdfEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun generatedPdfDao(): GeneratedPdfDao
}
