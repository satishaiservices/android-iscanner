package `in`.satishyadav.iscanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import `in`.satishyadav.iscanner.data.local.converter.IScannerTypeConverters
import `in`.satishyadav.iscanner.data.local.dao.DocumentDao
import `in`.satishyadav.iscanner.data.local.dao.SignatureDao
import `in`.satishyadav.iscanner.data.local.entity.SavedSignatureEntity
import `in`.satishyadav.iscanner.data.local.entity.ScannedDocumentEntity
import `in`.satishyadav.iscanner.data.local.entity.ScannedPageEntity

@Database(
    entities = [
        ScannedDocumentEntity::class,
        ScannedPageEntity::class,
        SavedSignatureEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(IScannerTypeConverters::class)
abstract class IScannerDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao
    abstract fun signatureDao(): SignatureDao

    companion object {
        const val DATABASE_NAME = "iscanner.db"

        fun create(appContext: Context): IScannerDatabase =
            Room.databaseBuilder(
                appContext,
                IScannerDatabase::class.java,
                DATABASE_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
    }
}
