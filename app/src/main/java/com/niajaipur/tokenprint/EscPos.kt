package com.niajaipur.tokenprint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import java.io.OutputStream

object EscPos {
    private fun flat(src: Bitmap): Bitmap {
        val w = (src.width / 8) * 8
        val out = Bitmap.createBitmap(w, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(src, 0f, 0f, null)
        return out
    }

    fun write(o: OutputStream, src: Bitmap, threshold: Int, feed: Int, cut: Boolean) {
        val bmp = flat(src)
        val w = bmp.width
        val rowBytes = w / 8
        val px = IntArray(w)
        val limit = maxOf(threshold, 150)
        var blackDots = 0L
        val rows = ArrayList<ByteArray>(bmp.height)
        for (y in 0 until bmp.height) {
            bmp.getPixels(px, 0, w, 0, y, w, 1)
            val row = ByteArray(rowBytes)
            for (bx in 0 until rowBytes) {
                var b = 0
                for (bit in 0 until 8) {
                    val p = px[bx * 8 + bit]
                    val lum = 0.299 * ((p shr 16) and 0xFF) +
                            0.587 * ((p shr 8) and 0xFF) +
                            0.114 * (p and 0xFF)
                    if (lum < limit) { b = b or (0x80 shr bit); blackDots++ }
                }
                row[bx] = b.toByte()
            }
            rows.add(row)
        }
        if (blackDots == 0L) throw Exception("Slip khali hai - image me koi content nahi mila")

        o.write(byteArrayOf(0x1B, 0x40))
        o.write(byteArrayOf(0x1B, 0x33, 0x00))
        var y = 0
        val chunk = 64
        while (y < bmp.height) {
            val h = minOf(chunk, bmp.height - y)
            o.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00,
                (rowBytes and 0xFF).toByte(), ((rowBytes shr 8) and 0xFF).toByte(),
                (h and 0xFF).toByte(), ((h shr 8) and 0xFF).toByte()))
            val data = ByteArray(rowBytes * h)
            for (r in 0 until h) System.arraycopy(rows[y + r], 0, data, r * rowBytes, rowBytes)
            o.write(data)
            o.flush()
            Thread.sleep(40)
            y += h
        }
        o.write(byteArrayOf(0x1B, 0x32))
        o.write(byteArrayOf(0x1B, 0x64, maxOf(feed, 3).toByte()))
        if (cut) o.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        o.flush()
    }
}
