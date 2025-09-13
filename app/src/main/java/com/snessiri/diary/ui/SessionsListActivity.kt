package com.snessiri.diary.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.divider.MaterialDividerItemDecoration
import com.google.android.material.snackbar.Snackbar
import com.snessiri.diary.R
import com.snessiri.diary.data.Session
import com.snessiri.diary.databinding.ActivityListBinding
import com.itextpdf.text.BaseColor
import com.itextpdf.text.Chunk
import com.itextpdf.text.Document
import com.itextpdf.text.Font
import com.itextpdf.text.PageSize
import com.itextpdf.text.Phrase
import com.itextpdf.text.pdf.BaseFont
import com.itextpdf.text.pdf.PdfPCell
import com.itextpdf.text.pdf.PdfPTable
import com.itextpdf.text.pdf.PdfWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SessionsListActivity : AppCompatActivity() {

    private lateinit var b: ActivityListBinding
    private val vm: SessionsListViewModel by viewModels()

    private lateinit var adapter: GroupedSessionAdapter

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

    private fun slotIndex(slot: String): Int =
        timeSlots.indexOf(slot).let { if (it >= 0) it else Int.MAX_VALUE }

    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun buildRows(sorted: List<Session>): List<GroupRow> {
        val rows = mutableListOf<GroupRow>()
        var currentDay: Long? = null
        for (s in sorted) {
            val day = startOfDay(s.dateMillis)
            if (day != currentDay) {
                currentDay = day
                rows += GroupRow.DayHeader(day)
            }
            rows += GroupRow.SessionItem(s)
        }
        return rows
    }

    // ====== منتقي "حفظ باسم" لإنشاء ملف PDF باسم ومكان يحددهما المستخدم ======
    private val createPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            writeSessionsPdfToUri(uri)
        } else {
            Snackbar.make(b.rootCoordinator, "تم الإلغاء، لم يتم إنشاء ملف.", Snackbar.LENGTH_LONG).show()
        }
    }

    // ====== كتابة محتوى السجل إلى Uri الذي اختاره المستخدم ======
    private fun writeSessionsPdfToUri(uri: Uri) {
        val sessionsList = vm.sessions.value ?: return
        if (sessionsList.isEmpty()) {
            Snackbar.make(b.rootCoordinator, "لا توجد حصص لحفظها", Snackbar.LENGTH_LONG).show()
            return
        }

        val document = Document(PageSize.A4, 24f, 24f, 24f, 24f)

        // نحصل على OutputStream من الـ ContentResolver
        val out = contentResolver.openOutputStream(uri) ?: run {
            Snackbar.make(b.rootCoordinator, "تعذّر فتح الملف للحفظ.", Snackbar.LENGTH_LONG).show()
            return
        }

        PdfWriter.getInstance(document, out)

        try {
            document.open()

            // خط عربي مضمّن + أنماط
            val baseFont = BaseFont.createFont("assets/arial.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED)
            val fDay   = Font(baseFont, 16f, Font.BOLD)
            val fBody  = Font(baseFont, 12f, Font.NORMAL)
            val fLabel = Font(baseFont, 12f, Font.BOLD)
            val fWarn  = Font(baseFont, 14f, Font.BOLD, BaseColor.RED)

            // ترتيب زمني
            val sorted = sessionsList.sortedWith(
                compareBy<Session> { startOfDay(it.dateMillis) }
                    .thenBy { slotIndex(it.timeSlot) }
                    .thenBy { it.id }
            )
            val grouped = sorted.groupBy { startOfDay(it.dateMillis) }

            val dayFmt = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
            dayFmt.numberFormat = java.text.NumberFormat.getInstance(Locale.US)
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            for ((day, daySessions) in grouped) {

                // --------- رأس اليوم داخل جدول RTL ---------
                val dayHeaderTable = PdfPTable(1).apply {
                    widthPercentage = 100f
                    setRunDirection(PdfWriter.RUN_DIRECTION_RTL)
                    spacingBefore = 8f
                    spacingAfter = 8f
                }
                val dayHeaderCell = PdfPCell(Phrase(dayFmt.format(Date(day)), fDay)).apply {
                    setRunDirection(PdfWriter.RUN_DIRECTION_RTL)
                    backgroundColor = BaseColor(238, 238, 238)
                    border = PdfPCell.BOX
                    horizontalAlignment = com.itextpdf.text.Element.ALIGN_CENTER
                    paddingTop = 10f
                    paddingBottom = 10f
                    paddingLeft = 12f
                    paddingRight = 12f
                }
                dayHeaderTable.addCell(dayHeaderCell)
                document.add(dayHeaderTable)
                // --------------------------------------------

                // جدول المحتوى: بطاقة واحدة لكل حصة — iText سيقسم تلقائياً عبر الصفحات
                val table = PdfPTable(1).apply {
                    widthPercentage = 100f
                    setRunDirection(PdfWriter.RUN_DIRECTION_RTL)
                    spacingBefore = 4f
                    spacingAfter = 10f
                    isSplitLate = false
                    isSplitRows = true
                }

                for (s in daySessions) {
                    val isNormal = s.status == getString(R.string.status_normal)

                    val ph = Phrase().apply {
                        setLeading(0f, 1.4f) // مسافة بين السطور
                        // عنوان البطاقة
                        add(Chunk("• المادة: ", fLabel));   add(Chunk("${s.subject}\n", fBody))
                        add(Chunk("• القسم: ", fLabel));    add(Chunk("${s.level} • ${s.stream} • ${s.className}\n", fBody))

                        if (isNormal) {
                            add(Chunk("• الوحدة: ", fLabel));   add(Chunk("${s.unit}\n", fBody))
                            add(Chunk("• الوضعية: ", fLabel));  add(Chunk("${s.situation}\n", fBody))
                            add(Chunk("• النشاط: ", fLabel));   add(Chunk("${s.activity.ifBlank { "—" }}\n", fBody))
                        } else {
                            add(Chunk("•  ", fLabel)); add(Chunk(s.status, fWarn)); add(Chunk("\n", fBody))
                        }

                        add(Chunk("• التاريخ والساعة: ", fLabel))
                        add(Chunk("${dateFmt.format(Date(s.dateMillis))} | ${s.timeSlot}\n", fBody))

                        // حقول غياب اختيارية (إن لم تكن موجودة، نتجاهل بهدوء)
                        runCatching {
                            val f = Session::class.java.getDeclaredField("teacherAbsent")
                            f.isAccessible = true
                            val tAbsent = (f.get(s) as? Boolean) ?: false
                            add(Chunk("• غياب الأستاذ: ", fLabel)); add(Chunk(if (tAbsent) "نعم" else "لا", fBody)); add(Chunk("\n", fBody))
                        }

                        runCatching {
                            val f = Session::class.java.getDeclaredField("absentStudentsCount")
                            f.isAccessible = true
                            val aCount = f.get(s) as? Int
                            add(Chunk("• غياب التلاميذ: ", fLabel)); add(Chunk(aCount?.toString() ?: "—", fBody)); add(Chunk("\n", fBody))
                        }

                        runCatching {
                            val f = Session::class.java.getDeclaredField("absentStudentsNames")
                            f.isAccessible = true
                            val names = f.get(s) as? String
                            if (!names.isNullOrBlank()) {
                                add(Chunk("• أسماء المتغيبين: ", fLabel)); add(Chunk(names, fBody)); add(Chunk("\n", fBody))
                            }
                        }
                    }

                    val cell = PdfPCell(ph).apply {
                        setRunDirection(PdfWriter.RUN_DIRECTION_RTL)
                        border = PdfPCell.BOX
                        paddingTop = 12f
                        paddingBottom = 12f
                        paddingLeft = 12f
                        paddingRight = 12f
                        setLeading(0f, 1.4f)
                    }
                    table.addCell(cell)
                }

                document.add(table)
            }

            Snackbar.make(b.rootCoordinator, "تم إنشاء الـPDF بنجاح.", Snackbar.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Snackbar.make(b.rootCoordinator, "فشل إنشاء الملف: ${e.message}", Snackbar.LENGTH_LONG).show()
        } finally {
            try { document.close() } catch (_: Exception) {}
            try { out.close() } catch (_: Exception) {}
        }
    }

    // يطلق منتقي "حفظ باسم" مع اسم افتراضي قابل للتعديل من المستخدم
    private fun saveSessionsAsPdf() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val suggestedName = "سجل الحصص_${today}.pdf"
        createPdfLauncher.launch(suggestedName)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityListBinding.inflate(layoutInflater)
        setContentView(b.root)

        setSupportActionBar(b.toolbar)

        adapter = GroupedSessionAdapter { session ->
            val i = Intent(this, EditSessionActivity::class.java)
            i.putExtra(EditSessionActivity.EXTRA_ID, session.id)
            startActivity(i)
        }

        b.rvSessions.layoutManager = LinearLayoutManager(this)
        b.rvSessions.adapter = adapter
        b.rvSessions.addItemDecoration(
            MaterialDividerItemDecoration(this, LinearLayoutManager.VERTICAL)
        )

        vm.sessions.observe(this) { list ->
            val sorted = list.sortedWith(
                compareBy<Session> { startOfDay(it.dateMillis) }
                    .thenBy { slotIndex(it.timeSlot) }
                    .thenBy { it.id }
            )
            val rows = buildRows(sorted)
            adapter.submit(rows)

            val isEmpty = rows.isEmpty()
            b.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            b.rvSessions.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        b.fabAdd.setOnClickListener {
            startActivity(Intent(this, EditSessionActivity::class.java))
        }

        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.START or ItemTouchHelper.END) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = false

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val pos = vh.bindingAdapterPosition
                when (val row = adapter.getAt(pos)) {
                    is GroupRow.SessionItem -> {
                        val removed = row.session
                        vm.delete(removed)
                        Snackbar.make(b.rvSessions, getString(R.string.deleted_session), Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo) { vm.insert(removed) }
                            .show()
                    }
                    is GroupRow.DayHeader -> adapter.notifyItemChanged(pos)
                }
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(b.rvSessions)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_list_extras, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_save_pdf -> { saveSessionsAsPdf(); true }
            R.id.action_help     -> { startActivity(Intent(this, HelpActivity::class.java)); true }
            R.id.action_about    -> { startActivity(Intent(this, AboutActivity::class.java)); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
