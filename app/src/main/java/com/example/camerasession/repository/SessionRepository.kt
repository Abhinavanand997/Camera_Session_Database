package com.example.camerasession.repository

import androidx.lifecycle.LiveData
import com.example.camerasession.data.Session
import com.example.camerasession.data.SessionDao

class SessionRepository(private val sessionDao: SessionDao) {

    val allSessions: LiveData<List<Session>> = sessionDao.getAllSessions()

    fun getSessionById(sessionId: String): LiveData<Session?> {
        return sessionDao.getSessionById(sessionId)
    }

    suspend fun insert(session: Session) {
        sessionDao.insertSession(session)
    }

    suspend fun delete(session: Session) {
        sessionDao.deleteSession(session)
    }

    suspend fun deleteAll() {
        sessionDao.deleteAllSessions()
    }
    suspend fun getAllSessionsSync(): List<Session> {
        return sessionDao.getAllSessionsSync()
    }
}
