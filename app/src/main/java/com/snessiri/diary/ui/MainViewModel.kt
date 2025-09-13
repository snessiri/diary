package com.snessiri.diary.ui

import android.app.Application
import androidx.lifecycle.*
import com.snessiri.diary.data.AppDb
import com.snessiri.diary.data.Session
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).sessionDao()
    val sessions: LiveData<List<Session>> = dao.observeAll()   // ✅

    fun save(session: Session) = viewModelScope.launch { dao.insert(session) }
}

