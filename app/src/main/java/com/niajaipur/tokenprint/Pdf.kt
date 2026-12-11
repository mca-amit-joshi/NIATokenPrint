package com.niajaipur.tokenprint

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Pdf {
    fun build(bmp: Bitmap, file: File) {
        val w = (bmp.width * 72f / 203f).toInt().coerceAtLeast(50)
        val h = (bmp.height * 72f / 203f).toInt().coerceAtLeast(50)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    fun saveToDownloads(c: Context, bmp: Bitmap): Uri {
        val name = "NIA_Token_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".pdf"
        val tmp = File(c.cacheDir, name)
        build(bmp, tmp)
        val v = ContentValues()
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        v.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NIA")
        val uri = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
            ?: throw Exception("PDF save nahi ho paya")
        val out = c.contentResolver.openOutputStream(uri) ?: throw Exception("PDF save nahi ho paya")
        out.use { o -> tmp.inputStream().use { it.copyTo(o) } }
        tmp.delete()
        return uri
    }

    fun systemPrint(act: Activity, bmp: Bitmap) {
        val f = File(act.cacheDir, "print.pdf")
        build(bmp, f)
        val pm = act.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print("NIA Token", PdfAdapter(f), PrintAttributes.Builder().build())
    }

    class PdfAdapter(private val file: File) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?, callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            val info = PrintDocumentInfo.Builder("NIA_Token.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?, destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?, callback: WriteResultCallback
        ) {
            try {
                FileInputStream(file).use { i ->
                    FileOutputStream(destination.fileDescriptor).use { o -> i.copyTo(o) }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
