package `in`.satishyadav.iscanner.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import `in`.satishyadav.iscanner.data.local.entity.SavedSignatureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SignatureDao {

    @Query("SELECT * FROM signatures ORDER BY createdAtEpochMs DESC")
    fun observeAllSignatures(): Flow<List<SavedSignatureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSignature(signature: SavedSignatureEntity)

    @Query("DELETE FROM signatures WHERE id = :signatureId")
    suspend fun deleteSignatureById(signatureId: String): Int
}
