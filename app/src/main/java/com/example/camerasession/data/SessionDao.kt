package com.example.camerasession.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface SessionDao {

    @Query("SELECT * FROM sessions ORDER BY timestamp DESC")
    fun getAllSessions(): LiveData<List<Session>>

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId")
    fun getSessionById(sessionId: String): LiveData<Session?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: Session)

    @Delete
    suspend fun deleteSession(session: Session)

    @Query("DELETE FROM sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT * FROM sessions ORDER BY timestamp DESC")
    suspend fun getAllSessionsSync(): List<Session>
}
