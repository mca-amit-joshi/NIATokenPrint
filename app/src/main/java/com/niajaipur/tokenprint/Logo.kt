package com.niajaipur.tokenprint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Logo {
    fun get(c: Context): Bitmap {
        val id = c.resources.getIdentifier("nia_logo", "drawable", c.packageName)
        if (id != 0) BitmapFactory.decodeResource(c.resources, id)?.let { return it }
        val f = File(c.filesDir, "logo.png")
        if (f.exists()) BitmapFactory.decodeFile(f.path)?.let { return it }
        return fallback()
    }

    private fun fallback(): Bitmap {
        val b = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#0F4C45")
        p.textSize = 84f
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        cv.drawText("NIA", 100f, 100f - (p.descent() + p.ascent()) / 2, p)
        return b
    }

    fun fetch(c: Context, site: String) {
        Thread {
            try {
                val u = URL(URL(site), "logo.png")
                val conn = u.openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                if (conn.responseCode == 200) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (BitmapFactory.decodeByteArray(bytes, 0, bytes.size) != null)
                        File(c.filesDir, "logo.png").writeBytes(bytes)
                }
            } catch (e: Exception) {
            }
        }.start()
    }
}
