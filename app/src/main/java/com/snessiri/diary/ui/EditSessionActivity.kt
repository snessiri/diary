package com.snessiri.diary.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.snessiri.diary.R
import com.snessiri.diary.data.Session
import com.snessiri.diary.databinding.ActivityEditBinding
import com.snessiri.diary.model.StaticData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EditSessionActivity : AppCompatActivity() {

    companion object { const val EXTRA_ID = "extra_id" }

    private lateinit var b: ActivityEditBinding
    private val vm: EditSessionViewModel by viewModels()

    private var dateMillis: Long = System.currentTimeMillis()
    private var editingId: Long? = null

    // فترات الحصص (ساعة واحدة)
    private val timeSlots = listOf(
        "08:00 - 09:00",
        "09:00 - 10:00",
        "10:00 - 11:00",
        "11:00 - 12:00",
        "14:00 - 15:00",
        "15:00 - 16:00",
        "16:00 - 17:00",
        "17:00 - 18:00"
    )
    private var selectedSlot: String = timeSlots.first()

    private val sessionStatuses by lazy {
        listOf(
            getString(R.string.status_normal),
            getString(R.string.status_teacher_absence),
            getString(R.string.status_student_absence)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityEditBinding.inflate(layoutInflater)
        setContentView(b.root)

        // تعبئة القوائم الثابتة (مستوى/مادة)
        setupDropdown(b.spLevel, StaticData.levels)
        setupDropdown(b.spSubject, StaticData.subjects)
        setupDropdown(b.spStatus, sessionStatuses)

        // ✅ تم تعديل هذا الجزء ليتم إخفاء حقول الدرس فقط عند اختيار حالة الغياب
        b.spStatus.setOnItemClickListener { _, _, pos, _ ->
            val selectedStatus = sessionStatuses[pos]
            val isNormal = selectedStatus == getString(R.string.status_normal)

            val visibility = if (isNormal) View.VISIBLE else View.GONE
            b.tvLessonContentTitle.visibility = visibility
            b.tilUnit.visibility = visibility
            b.tilSituation.visibility = visibility
            b.tilActivity.visibility = visibility

            if (!isNormal) {
                b.spUnit.setText(null, false)
                b.spSituation.setText(null, false)
                b.etActivity.setText("")
            }
        }

        // تغيير المستوى => يحدّث الشعب + الأقسام + الوحدات + الوضعيات
        b.spLevel.setOnItemClickListener { _, _, pos, _ ->
            val level = StaticData.levels[pos]
            setupDropdown(b.spStream, StaticData.streamsByLevel[level] ?: emptyList())
            setupDropdown(b.spClass, emptyList())
            setupDropdown(b.spUnit, emptyList())
            setupDropdown(b.spSituation, emptyList())
            refreshUnits()
        }

        // تغيير الشعبة => يحدّث الأقسام
        b.spStream.setOnItemClickListener { _, _, _, _ ->
            val level = b.spLevel.text.toString()
            val stream = b.spStream.text.toString()
            setupDropdown(b.spClass, StaticData.classesFor(level, stream))
        }

        // تغيير المادة => يحدّث الوحدات/الوضعيات
        b.spSubject.setOnItemClickListener { _, _, _, _ -> refreshUnits() }

        // اختيار التاريخ
        b.btnDate.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    val cal = Calendar.getInstance()
                    cal.set(y, m, d, 0, 0, 0)
                    dateMillis = cal.timeInMillis
                    b.btnDate.text = "%04d-%02d-%02d".format(y, m + 1, d)
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        // اختيار الفترة (بدل TimePicker)
        b.btnTime.setOnClickListener {
            val pre = timeSlots.indexOf(selectedSlot).coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("اختر الفترة")
                .setSingleChoiceItems(timeSlots.toTypedArray(), pre) { dlg, which ->
                    selectedSlot = timeSlots[which]
                    b.btnTime.text = selectedSlot
                    dlg.dismiss()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        // وضع التعديل أم الإضافة؟
        editingId = intent.getLongExtra(EXTRA_ID, -1L).takeIf { it > 0 }
        if (editingId == null) {
            initCreateMode()
        } else {
            loadForEdit(editingId!!)
        }

        // حفظ
        b.btnSave.setOnClickListener {
            // إضافة التحقق من صحة المدخلات
            if (validateInputs()) {
                val session = Session(
                    id = editingId ?: 0L,
                    dateMillis = dateMillis,
                    timeSlot = selectedSlot,
                    level = b.spLevel.text.toString(),
                    stream = b.spStream.text.toString(),
                    className = b.spClass.text.toString(),
                    subject = b.spSubject.text.toString(),
                    unit = b.spUnit.text.toString(),
                    situation = b.spSituation.text.toString(),
                    activity = b.etActivity.text?.toString().orEmpty(),
                    status = b.spStatus.text.toString()
                )
                if (editingId == null) vm.insert(session) else vm.update(session)
                finish()
            } else {
                Snackbar.make(b.root, "يجب ملء جميع القوائم المنسدلة!", Snackbar.LENGTH_LONG).show()
            }
        }

        // إلغاء
        b.btnCancel.setOnClickListener { finish() }
    }

    private fun validateInputs(): Boolean {
        if (b.spLevel.text.isNullOrEmpty()) {
            b.spLevel.error = "هذا الحقل مطلوب"
            b.spLevel.showDropDown()
            return false
        }
        if (b.spStream.text.isNullOrEmpty()) {
            b.spStream.error = "هذا الحقل مطلوب"
            b.spStream.showDropDown()
            return false
        }
        if (b.spClass.text.isNullOrEmpty()) {
            b.spClass.error = "هذا الحقل مطلوب"
            b.spClass.showDropDown()
            return false
        }
        if (b.spStatus.text.isNullOrEmpty()) {
            b.spStatus.error = "هذا الحقل مطلوب"
            b.spStatus.showDropDown()
            return false
        }

        val selectedStatus = b.spStatus.text.toString()
        if (selectedStatus == getString(R.string.status_normal)) {
            if (b.spSubject.text.isNullOrEmpty()) {
                b.spSubject.error = "هذا الحقل مطلوب"
                b.spSubject.showDropDown()
                return false
            }
            if (b.spUnit.text.isNullOrEmpty()) {
                b.spUnit.error = "هذا الحقل مطلوب"
                b.spUnit.showDropDown()
                return false
            }
            if (b.spSituation.text.isNullOrEmpty()) {
                b.spSituation.error = "هذا الحقل مطلوب"
                b.spSituation.showDropDown()
                return false
            }
        }
        return true
    }

    private fun initCreateMode() {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        b.btnDate.text = df.format(Date(dateMillis))
        selectedSlot = timeSlots.first()
        b.btnTime.text = selectedSlot

        b.etActivity.setText("")

        setupDropdown(b.spStream, emptyList())
        setupDropdown(b.spClass, emptyList())
        setupDropdown(b.spUnit, emptyList())
        setupDropdown(b.spSituation, emptyList())

        b.spLevel.setText(null, false)
        b.spSubject.setText(null, false)
        b.spStream.setText(null, false)
        b.spClass.setText(null, false)
        b.spUnit.setText(null, false)
        b.spSituation.setText(null, false)

        b.spStatus.setText(sessionStatuses.first(), false)

        b.tvLessonContentTitle.visibility = View.VISIBLE
        b.tilSubject.visibility = View.VISIBLE
        b.tilUnit.visibility = View.VISIBLE
        b.tilSituation.visibility = View.VISIBLE
        b.tilActivity.visibility = View.VISIBLE
    }

    private fun loadForEdit(id: Long) {
        vm.load(id) { s ->
            s ?: return@load

            dateMillis = s.dateMillis
            val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            b.btnDate.text = df.format(Date(dateMillis))

            selectedSlot = s.timeSlot
            b.btnTime.text = selectedSlot

            b.spLevel.setText(s.level, false)
            b.spSubject.setText(s.subject, false)

            setupDropdown(b.spStream, StaticData.streamsByLevel[s.level] ?: emptyList())
            b.spStream.setText(s.stream, false)

            setupDropdown(b.spClass, StaticData.classesFor(s.level, s.stream))
            b.spClass.setText(s.className, false)

            val uws = StaticData.unitsFor(s.level, s.subject)
            setupDropdown(b.spUnit, uws.map { it.unit })
            b.spUnit.setText(s.unit, false)

            val idx = uws.indexOfFirst { it.unit == s.unit }
            if (idx >= 0) {
                setupDropdown(b.spSituation, uws[idx].situations)
                b.spSituation.setText(s.situation, false)
            } else {
                setupDropdown(b.spSituation, emptyList())
                b.spSituation.setText(null, false)
            }

            b.etActivity.setText(s.activity)
            b.spStatus.setText(s.status, false)

            val isNormal = s.status == getString(R.string.status_normal)
            val visibility = if (isNormal) View.VISIBLE else View.GONE
            b.tvLessonContentTitle.visibility = visibility
            b.tilSubject.visibility = View.VISIBLE // ✅ هذا الحقل يجب أن يظل مرئياً
            b.tilUnit.visibility = visibility
            b.tilSituation.visibility = visibility
            b.tilActivity.visibility = visibility
        }
    }

    private fun setupDropdown(view: MaterialAutoCompleteTextView, items: List<String>) {
        view.dismissDropDown()

        @Suppress("UNCHECKED_CAST")
        val old = (view.adapter as? android.widget.ArrayAdapter<String>)?.let { adp ->
            (0 until adp.count).map { adp.getItem(it).orEmpty() }
        } ?: emptyList()

        if (old == items) return

        view.isEnabled = false

        if (items.isEmpty()) {
            view.setAdapter(null)
            if (view.text?.isNotEmpty() == true) view.setText(null, false)
            view.isEnabled = false
            return
        }

        val adapter = android.widget.ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            items
        )
        view.setAdapter(adapter)

        val current = view.text?.toString().orEmpty()
        if (current.isNotEmpty() && !items.contains(current)) {
            view.setText(null, false)
        }

        view.setOnClickListener { v ->
            (v as? MaterialAutoCompleteTextView)?.post { v.showDropDown() }
        }
        view.setOnFocusChangeListener(null)

        view.isEnabled = true
    }

    private fun refreshUnits() {
        val level = b.spLevel.text.toString()
        val subject = b.spSubject.text.toString()
        val uws = StaticData.unitsFor(level, subject)

        setupDropdown(b.spUnit, uws.map { it.unit })
        setupDropdown(b.spSituation, emptyList())

        b.spUnit.setOnItemClickListener { _, _, pos, _ ->
            setupDropdown(b.spSituation, uws.getOrNull(pos)?.situations ?: emptyList())
        }
    }
}