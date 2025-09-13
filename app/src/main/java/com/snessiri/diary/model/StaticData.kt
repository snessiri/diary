package com.snessiri.diary.model

import android.content.Context
import org.json.JSONObject

object StaticData {

    // =================== قوائم المستوى/المادة/الشُّعب ===================
    val levels = listOf("1 ثانوي", "2 ثانوي", "3 ثانوي")
    val subjects = listOf("التاريخ", "الجغرافيا")

    val streamsByLevel: Map<String, List<String>> = mapOf(
        "1 ثانوي" to listOf("ج م آ", "ج م ع ت"),
        "2 ثانوي" to listOf("آ ف", "لغات", "هط", "عت", "ت إ"),
        "3 ثانوي" to listOf("آ ف", "لغات", "هط", "عت", "ت إ")
    )

    fun classesFor(level: String, stream: String): List<String> =
        (1..8).map { "قسم $it" } // عدّل إن أردت أسماء أقسام محددة

    // =================== الوحدات/الوضعيات من ملفات JSON ===================
    data class UnitWithSituations(val unit: String, val situations: List<String>)

    // Map<level, Map<subject, List<UnitWithSituations>>>
    private var unitsCache: MutableMap<String, Map<String, List<UnitWithSituations>>>? = null

    /** استدعِ مرة واحدة من Application */
    fun init(context: Context) {
        _appContext = context.applicationContext
    }

    fun unitsFor(level: String, subject: String, ctx: Context? = appContext()): List<UnitWithSituations> {
        val c = ctx ?: return emptyList()
        ensureLoaded(c)
        val map = unitsCache ?: return emptyList()
        return map[level]?.get(subject) ?: emptyList()
    }

    // =================== داخلي: تحميل ودمج JSON ===================
    private fun ensureLoaded(ctx: Context) {
        if (unitsCache != null) return
        unitsCache = mutableMapOf()

        readJsonFromAssets(ctx, "units_1as.json")?.let { mergeUnitsJson(it) }
        readJsonFromAssets(ctx, "units_2as.json")?.let { mergeUnitsJson(it) }
        readJsonFromAssets(ctx, "units_3as.json")?.let { mergeUnitsJson(it) }
        // لاحقاً أضف ملفات أخرى هنا بنفس السطر
    }

    private fun readJsonFromAssets(ctx: Context, fileName: String): JSONObject? = try {
        val text = ctx.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        JSONObject(text)
    } catch (_: Exception) { null }
    // طريقة القراءة من assets بهذه الصيغة موثّقة ومستخدمة على نطاق واسع. :contentReference[oaicite:2]{index=2}

    private fun mergeUnitsJson(json: JSONObject) {
        val root = unitsCache!!
        json.keys().forEach { levelKey ->
            val levelObj = json.optJSONObject(levelKey) ?: return@forEach
            val subjMap = mutableMapOf<String, List<UnitWithSituations>>()

            levelObj.keys().forEach { subjectKey ->
                val arr = levelObj.optJSONArray(subjectKey) ?: return@forEach
                val list = mutableListOf<UnitWithSituations>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("unit")
                    val sitsArr = item.optJSONArray("situations")
                    val sits = mutableListOf<String>()
                    if (sitsArr != null) for (j in 0 until sitsArr.length()) sits += sitsArr.optString(j)
                    if (title.isNotBlank()) list += UnitWithSituations(title, sits)
                }
                subjMap[subjectKey] = list
            }

            val prev = root[levelKey]?.toMutableMap() ?: mutableMapOf()
            prev.putAll(subjMap)
            root[levelKey] = prev
        }
    }

    // =================== Context مساعد ===================
    private var _appContext: Context? = null
    private fun appContext() = _appContext
}
