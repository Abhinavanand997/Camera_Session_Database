package com.example.camerasession.viewmodel

import android.content.Context
import java.io.File
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.example.camerasession.data.Session
import com.example.camerasession.data.SessionDatabase
import com.example.camerasession.repository.SessionRepository
import kotlinx.coroutines.launch

class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SessionRepository
    val allSessions: LiveData<List<Session>>

    init {
        val sessionDao = SessionDatabase.getDatabase(application).sessionDao()
        repository = SessionRepository(sessionDao)
        allSessions = repository.allSessions
    }

    fun insert(session: Session) = viewModelScope.launch {
        repository.insert(session)
    }

    fun delete(session: Session) = viewModelScope.launch {
        repository.delete(session)
    }

    fun deleteAll() = viewModelScope.launch {
        repository.deleteAll()
    }

    fun getSessionById(sessionId: String): LiveData<Session?> {
        return repository.getSessionById(sessionId)
    }
    fun syncSessionsWithFileSystem(context: Context) = viewModelScope.launch {
        val allSessions = repository.getAllSessionsSync()
        allSessions.forEach { session ->
            val sessionFolder = File(context.getExternalFilesDir(null), "Sessions/${session.sessionId}")
            if (!sessionFolder.exists()) {

                repository.delete(session)
            } else {

                val actualImageCount = sessionFolder.listFiles { file ->
                    file.extension.lowercase() in listOf("jpg", "jpeg", "png")
                }?.size ?: 0

                if (actualImageCount != session.imageCount) {

                    val updatedSession = session.copy(imageCount = actualImageCount)
                    repository.insert(updatedSession)
                }
            }
        }
    }
}
