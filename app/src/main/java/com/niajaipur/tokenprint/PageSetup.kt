package com.niajaipur.tokenprint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

object PageSetup {
    fun dots(c: Context): Int = when (Printer.prefs(c).getString("paper", "80")) {
        "58" -> 384
        "72" -> 512
        else -> 576
    }

    fun label(c: Context): String = when (Printer.prefs(c).getString("paper", "80")) {
        "58" -> "58 mm roll"
        "72" -> "72 mm roll"
        else -> "80 mm roll"
    }

    fun apply(c: Context, src: Bitmap): Bitmap {
        val width = dots(c)
        val scale = Printer.prefs(c).getInt("scale", 100).coerceIn(40, 100) / 100f
        val tw = (width * scale).toInt().coerceAtLeast(8)
        val th = (src.height.toLong() * tw / src.width).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(width, th, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        cv.drawColor(Color.WHITE)
        val scaled = Bitmap.createScaledBitmap(src, tw, th, true)
        cv.drawBitmap(scaled, (width - tw) / 2f, 0f, null)
        return out
    }
}
