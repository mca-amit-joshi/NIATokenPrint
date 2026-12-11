package com.niajaipur.tokenprint

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class PreviewActivity : AppCompatActivity() {
    private lateinit var bmp: Bitmap
    private lateinit var tvStatus: TextView
    private lateinit var btnPrint: Button
    private lateinit var btnClose: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("path")
        val src = if (path == null) null else BitmapFactory.decodeFile(path)
        if (src == null) { finish(); return }
        bmp = PageSetup.apply(this, src)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.addView(Ui.header(this, "Print Preview", "Token slip \u2022 " + PageSetup.label(this)))

        val sv = ScrollView(this)
        root.addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val holder = LinearLayout(this)
        holder.orientation = LinearLayout.VERTICAL
        holder.gravity = Gravity.CENTER_HORIZONTAL
        holder.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16))
        sv.addView(holder)

        val iv = ImageView(this)
        iv.setImageBitmap(bmp)
        iv.adjustViewBounds = true
        iv.setBackgroundColor(Color.WHITE)
        iv.elevation = Ui.dp(this, 6).toFloat()
        holder.addView(iv, LinearLayout.LayoutParams(
            Ui.dp(this, 300 * bmp.width / 576), LinearLayout.LayoutParams.WRAP_CONTENT))

        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = Ui.rounded(this, Color.WHITE, 20)
        panel.elevation = Ui.dp(this, 10).toFloat()
        panel.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14))
        root.addView(panel, Ui.params(this))

        tvStatus = TextView(this)
        tvStatus.textSize = 14f
        panel.addView(tvStatus)
        panel.addView(Ui.button(this, "Printer dobara check karein", false) { checkPrinter() },
            Ui.params(this, 8))

        btnPrint = Ui.button(this, "Print karein") { doPrint() }
        panel.addView(btnPrint, Ui.params(this, 10))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val b1 = Ui.button(this, "Save PDF", false) { savePdf() }
        val b2 = Ui.button(this, "System Print", false) { systemPrint() }
        val lp1 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lp1.rightMargin = Ui.dp(this, 6)
        val lp2 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        lp2.leftMargin = Ui.dp(this, 6)
        row.addView(b1, lp1)
        row.addView(b2, lp2)
        panel.addView(row, Ui.params(this, 6))

        btnClose = Ui.button(this, "Band karein", false) { finish() }
        panel.addView(btnClose, Ui.params(this, 6))

        setContentView(root)
        checkPrinter()
    }

    private fun setStatus(ok: Boolean, msg: String) {
        tvStatus.setTextColor(if (ok) Color.rgb(0, 128, 0) else Color.rgb(200, 30, 30))
        tvStatus.text = "\u25CF " + msg
    }

    private fun checkPrinter() {
        tvStatus.setTextColor(Color.DKGRAY)
        tvStatus.text = "\u25CF Printer check ho raha hai..."
        Printer.check(this) { ok, msg ->
            if (ok) setStatus(true, msg)
            else setStatus(false, msg + ". Preview dekh sakte hain aur Save PDF kar sakte hain; slip \"Saved Slips\" me bhi rahegi.")
        }
    }

    private fun doPrint() {
        btnPrint.isEnabled = false
        btnPrint.text = "Print ho raha hai..."
        Printer.printAsync(this, bmp) { ok, msg ->
            btnPrint.isEnabled = true
            btnPrint.text = if (ok) "Dobara print karein" else "Print karein"
            setStatus(ok, msg)
            if (ok) {
                setResult(RESULT_OK, Intent().putExtra("msg", msg))
                btnClose.text = "Done - wapas jayein"
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Print nahi hua - Save PDF ya System Print use kar sakte hain", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun savePdf() {
        try {
            val uri = Pdf.saveToDownloads(this, bmp)
            AlertDialog.Builder(this)
                .setTitle("PDF save ho gaya")
                .setMessage("Downloads/NIA folder me save hua.")
                .setPositiveButton("Kholein") { _, _ ->
                    val i = Intent(Intent.ACTION_VIEW)
                    i.setDataAndType(uri, "application/pdf")
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    try { startActivity(i) } catch (e: Exception) {
                        Toast.makeText(this, "PDF viewer app nahi mila", Toast.LENGTH_LONG).show()
                    }
                }
                .setNeutralButton("Share") { _, _ ->
                    val i = Intent(Intent.ACTION_SEND)
                    i.type = "application/pdf"
                    i.putExtra(Intent.EXTRA_STREAM, uri)
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(Intent.createChooser(i, "PDF share karein"))
                }
                .setNegativeButton("OK", null)
                .show()
        } catch (e: Exception) {
            Toast.makeText(this, "PDF error: " + e.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun systemPrint() {
        try {
            Pdf.systemPrint(this, bmp)
        } catch (e: Exception) {
            Toast.makeText(this, "Print service error: " + e.message, Toast.LENGTH_LONG).show()
        }
    }
}
