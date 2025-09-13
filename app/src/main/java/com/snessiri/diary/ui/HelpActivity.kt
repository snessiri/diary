package com.snessiri.diary.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.snessiri.diary.databinding.ActivityHelpBinding
import com.snessiri.diary.R


class HelpActivity : AppCompatActivity() {
    private lateinit var b: ActivityHelpBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityHelpBinding.inflate(layoutInflater)
        setContentView(b.root)

        supportActionBar?.title = "تعليمات الاستعمال"

        // المحتوى من strings.xml
        b.tvIntro.text = getString(R.string.help_intro)
        b.tvAdd.text = getString(R.string.help_add_session)
        b.tvEdit.text = getString(R.string.help_edit_session)
        b.tvDelete.text = getString(R.string.help_delete_session)
        b.tvGroups.text = getString(R.string.help_groups)
        b.tvTips.text = getString(R.string.help_tips)
    }
}
