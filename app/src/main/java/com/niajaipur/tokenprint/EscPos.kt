package com.niajaipur.tokenprint

import android.graphics.Bitmap
import java.io.OutputStream

object EscPos {
    private const val WIDTH = 576   // 80mm @ 203dpi

    fun write(o: OutputStream, src: Bitmap) {
        val bmp = if (src.width == WIDTH) src else
            Bitmap.createScaledBitmap(src, WIDTH, src.height * WIDTH / src.width, true)
        val rowBytes = WIDTH / 8
        val px = IntArray(WIDTH)
        o.write(byteArrayOf(0x1B, 0x40))
        var y = 0
        while (y < bmp.height) {
            val h = minOf(255, bmp.height - y)
            o.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00,
                (rowBytes and 0xFF).toByte(), (rowBytes shr 8).toByte(),
                (h and 0xFF).toByte(), (h shr 8).toByte()))
            val data = ByteArray(rowBytes * h)
            for (r in 0 until h) {
                bmp.getPixels(px, 0, WIDTH, 0, y + r, WIDTH, 1)
                for (bx in 0 until rowBytes) {
                    var b = 0
                    for (bit in 0 until 8) {
                        val p = px[bx * 8 + bit]
                        val a = (p ushr 24) and 0xFF
                        val lum = 0.299 * ((p shr 16) and 0xFF) +
                                0.587 * ((p shr 8) and 0xFF) +
                                0.114 * (p and 0xFF)
                        if (a > 128 && lum < 140) b = b or (0x80 shr bit)
                    }
                    data[r * rowBytes + bx] = b.toByte()
                }
            }
            o.write(data)
            y += h
        }
        o.write(byteArrayOf(0x1B, 0x64, 0x04))
        o.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        o.flush()
    }
}
