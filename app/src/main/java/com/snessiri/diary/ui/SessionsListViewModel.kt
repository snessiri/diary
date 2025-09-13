package com.snessiri.diary.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snessiri.diary.data.AppDb
import com.snessiri.diary.data.Session
import kotlinx.coroutines.launch

class SessionsListViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).sessionDao()
    val sessions = dao.observeAll()

    fun delete(item: Session) = viewModelScope.launch { dao.delete(item) }
    fun insert(item: Session) = viewModelScope.launch { dao.insert(item) }

}
