package com.snessiri.diary.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.snessiri.diary.BuildConfig
import com.snessiri.diary.R
import com.snessiri.diary.databinding.ActivityAboutBinding

class AboutActivity : AppCompatActivity() {
    private lateinit var b: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(b.root)

        // عنوان شريط التطبيق (اختياري)
        supportActionBar?.title = "حول التطبيق"

        // تعبئة النصوص الديناميكية

        b.tvVersion.text = "الإصدار: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        b.tvDesc.text = getString(R.string.about_description)
        b.tvDev.text = getString(R.string.about_developer)
        b.tvContact.text = getString(R.string.about_contact)
        b.tvRights.text = getString(R.string.about_rights)
    }
}
