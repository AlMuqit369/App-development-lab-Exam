package com.cse489.landmarks.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LandmarkDao {
    @Query("SELECT * FROM landmarks ORDER BY score DESC")
    fun observeAll(): Flow<List<LandmarkEntity>>

    @Query("SELECT * FROM landmarks WHERE id = :id")
    suspend fun getById(id: Int): LandmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LandmarkEntity>)

    @Query("DELETE FROM landmarks")
    suspend fun clear()

    @Query("DELETE FROM landmarks WHERE id = :id")
    suspend fun deleteById(id: Int)

    /** Server list is the truth: anything soft-deleted on the server disappears here too. */
    @Transaction
    suspend fun replaceAll(items: List<LandmarkEntity>) {
        clear()
        insertAll(items)
    }
}

@Dao
interface DeletedLandmarkDao {
    @Query("SELECT * FROM deleted_landmarks ORDER BY deletedAt DESC")
    fun observeAll(): Flow<List<DeletedLandmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DeletedLandmarkEntity)

    @Query("DELETE FROM deleted_landmarks WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits WHERE status = :status ORDER BY createdAt ASC")
    suspend fun getByStatus(status: String): List<VisitEntity>

    @Query("SELECT COUNT(*) FROM visits WHERE status IN ('QUEUED', 'PENDING')")
    suspend fun countUnfinished(): Int

    @Query("SELECT * FROM visits WHERE status IN ('DONE', 'FAILED') AND notified = 0")
    fun observeUnnotifiedFinished(): Flow<List<VisitEntity>>

    @Query("UPDATE visits SET notified = 1 WHERE localId = :localId")
    suspend fun markNotified(localId: Long)

    @Insert
    suspend fun insert(visit: VisitEntity): Long

    @Update
    suspend fun update(visit: VisitEntity)
}
