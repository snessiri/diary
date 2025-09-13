package com.snessiri.diary.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snessiri.diary.data.AppDb
import com.snessiri.diary.data.Session
import kotlinx.coroutines.launch

class EditSessionViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).sessionDao()

    fun load(id: Long, onLoaded: (Session?) -> Unit) = viewModelScope.launch {
        onLoaded(dao.getById(id))
    }

    fun insert(s: Session) = viewModelScope.launch { dao.insert(s) }
    fun update(s: Session) = viewModelScope.launch { dao.update(s) }
}


