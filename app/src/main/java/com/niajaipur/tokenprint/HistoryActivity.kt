package com.niajaipur.tokenprint

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.addView(Ui.header(this, "Saved Slips", "Pichli 30 slips \u2022 dobara print/PDF"))
        val sv = ScrollView(this)
        root.addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        val pad = Ui.dp(this, 12)
        list.setPadding(pad, pad, pad, pad)
        sv.addView(list)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        list.removeAllViews()
        val files = File(filesDir, "history").listFiles()
            ?.filter { it.name.endsWith(".png") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            val t = TextView(this)
            t.text = "Abhi koi slip save nahi hai."
            t.textSize = 15f
            t.setTextColor(Color.DKGRAY)
            list.addView(t)
            return
        }
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault())
        for (f in files) {
            val card = Ui.card(this, null)
            val t = TextView(this)
            t.text = fmt.format(Date(f.lastModified()))
            t.textSize = 15f
            t.setTextColor(Color.BLACK)
            card.addView(t)
            card.addView(Ui.button(this, "Preview / Print / PDF", false) {
                startActivity(Intent(this, PreviewActivity::class.java).putExtra("path", f.path))
            }, Ui.params(this, 8))
            list.addView(card, Ui.params(this, 10))
        }
    }
}
