package com.snessiri.diary.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val timeSlot: String,
    val level: String,        // 1 ثانوي / 2 ثانوي / 3 ثانوي
    val stream: String,       // حسب المستوى
    val className: String,    // القسم (من القائمة الجاهزة)
    val subject: String,      // تاريخ أو جغرافيا
    val unit: String,         // الوحدة التعليمية
    val situation: String,    // الوضعية التعلمية
    val activity: String,      // يكتبه الأستاذ
    val status: String // ✅ حقل الحالة الجديد
)