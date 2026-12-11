package com.niajaipur.tokenprint

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        // Website URL baad me app ke "Printer" setting se bhi badal sakte hain
        const val DEFAULT_URL = "https://YOUR-SITE.example/register.php"
    }

    private lateinit var web: WebView
    private lateinit var splash: View
    private var loadedUrl = ""
    private var splashHiding = false
    private val t0 = SystemClock.uptimeMillis()
    private val handler = Handler(Looper.getMainLooper())

    private val previewLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r ->
        val ok = r.resultCode == RESULT_OK
        val msg = r.data?.getStringExtra("msg") ?: (if (ok) "Print ho gaya" else "Print nahi hua")
        notifyWeb(ok, msg)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val gear = Button(this)
        gear.text = "\u2699 Menu"
        gear.textSize = 12f
        gear.isAllCaps = false
        gear.setTextColor(Color.WHITE)
        gear.background = Ui.rounded(this, Color.parseColor("#CC0F4C45"), 20)
        gear.stateListAnimator = null
        gear.setOnClickListener { showMenu() }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 40),
            Gravity.BOTTOM or Gravity.END)
        val m = Ui.dp(this, 14)
        lp.setMargins(0, 0, m, m)
        root.addView(gear, lp)

        splash = buildSplash()
        root.addView(splash, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) { injectPrintHook(view); hideSplash() }
            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
                if (req.isForMainFrame) {
                    view.loadDataWithBaseURL(null, errorHtml(), "text/html", "utf-8", null)
                    hideSplash()
                }
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
        handler.postDelayed({ hideSplash() }, 7000)

        val p = Printer.prefs(this)
        if (!p.getBoolean("asked", false)) {
            p.edit().putBoolean("asked", true).apply()
            AlertDialog.Builder(this)
                .setTitle("Printer set karein?")
                .setMessage("Printer aur website ki setting abhi kar sakte hain. Baad me bhi \"Menu\" se ho jayegi.")
                .setPositiveButton("Setting kholein") { _, _ -> openSettings() }
                .setNegativeButton("Baad me", null)
                .show()
        }
    }

    private fun showMenu() {
        AlertDialog.Builder(this)
            .setTitle("Menu")

            
            .setItems(arrayOf("Printer & Page Setting", "Saved Slips (dobara print / PDF)", "Page reload", "Demo slip se Preview test")) { _, i ->
                when (i) {
                    0 -> openSettings()
                    1 -> startActivity(Intent(this, HistoryActivity::class.java))
                    2 -> web.loadUrl(loadedUrl) else -> demoSlip()
                }
            }
            .show()
    }

    private fun buildSplash(): View {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.gravity = Gravity.CENTER
        l.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#0C5A4A"), Ui.G1))
        l.isClickable = true
        l.addView(Ui.logoView(this, 120))
        val t = TextView(this)
        t.text = "NIA Jaipur"
        t.textSize = 26f
        t.setTextColor(Color.WHITE)
        t.typeface = android.graphics.Typeface.DEFAULT_BOLD
        t.gravity = Gravity.CENTER
        t.setPadding(0, Ui.dp(this, 18), 0, 0)
        l.addView(t)
        val s = TextView(this)
        s.text = "Online Registration \u2022 Token Print"
        s.textSize = 14f
        s.setTextColor(Color.parseColor("#CFE8DC"))
        s.gravity = Gravity.CENTER
        s.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 28))
        l.addView(s)
        l.addView(ProgressBar(this))
        return l
    }

    private fun errorHtml(): String =
        "<html><body style='font-family:sans-serif;text-align:center;padding:40px;background:#eef3f1'>" +
        "<h2 style='color:#0f4c45'>Website nahi khul rahi</h2>" +
        "<p>Internet ya server check karein.</p>" +
        "<button style='font-size:18px;padding:12px 28px;border:0;border-radius:10px;background:#1b8a55;color:#fff' " +
        "onclick='Android.reload()'>Dobara koshish karein</button></body></html>"

    private fun hideSplash() {
        if (splashHiding) return
        splashHiding = true
        val wait = maxOf(0L, 1400L - (SystemClock.uptimeMillis() - t0))
        handler.postDelayed({
            splash.animate().alpha(0f).setDuration(400).withEndAction { splash.visibility = View.GONE }.start()
        }, wait)
    }

    override fun onResume() {
        super.onResume()
        val u = Printer.prefs(this).getString("url", DEFAULT_URL) ?: DEFAULT_URL
        if (u != loadedUrl) {
            loadedUrl = u
            web.loadUrl(u)
            Logo.fetch(this, u)
        }
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun notifyWeb(ok: Boolean, msg: String) {
        web.evaluateJavascript(
            "window.onPrintResult&&window.onPrintResult(" + ok + "," + JSONObject.quote(msg) + ")", null)
    }

    private fun saveHistory(bmp: Bitmap): File {
        val dir = File(filesDir, "history")
        dir.mkdirs()
        val f = File(dir, "slip_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(30)?.forEach { it.delete() }
        return f
    }

    private fun openPreview(f: File) {
        previewLauncher.launch(Intent(this, PreviewActivity::class.java).putExtra("path", f.path))
    }





        private fun injectPrintHook(v: WebView?) {
        v?.evaluateJavascript(
            "(function(){if(window.__niaHook)return;window.__niaHook=true;var o=window.print;" +
            "window.print=function(){var i=document.getElementById('printImg');" +
            "if(i&&i.src&&window.Android&&Android.printImage){Android.printImage(i.src);}" +
            "else{o.call(window);}};})()", null)
    }

    private fun demoSlip() {
        val b = Bitmap.createBitmap(576, 420, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        c.drawColor(Color.WHITE)
        val pt = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        pt.color = Color.BLACK
        pt.textAlign = android.graphics.Paint.Align.CENTER
        pt.isFakeBoldText = true
        pt.textSize = 36f
        c.drawText("NIA JAIPUR", 288f, 60f, pt)
        pt.textSize = 26f
        c.drawText("DEMO TOKEN SLIP", 288f, 110f, pt)
        pt.textSize = 110f
        c.drawText("0004", 288f, 250f, pt)
        pt.textSize = 24f
        c.drawText("Preview / Print test", 288f, 320f, pt)
        openPreview(saveHistory(b))
    }



    
    private fun directPrint(bmp: Bitmap, f: File) {
        val finalBmp = PageSetup.apply(this, bmp)
        toast("Print bhej rahe hain...")
        Printer.printAsync(this, finalBmp) { ok, msg ->
            if (ok) toast(msg) else AlertDialog.Builder(this)
                .setTitle("Print nahi hua")
                .setMessage(msg)
                .setPositiveButton("Preview / PDF") { _, _ -> openPreview(f) }
                .setNeutralButton("Setting") { _, _ -> openSettings() }
                .setNegativeButton("OK", null)
                .show()
            notifyWeb(ok, msg)
        }
    }

    inner class Bridge {
        @JavascriptInterface
        fun isApp(): Boolean = true

        @JavascriptInterface
        fun reload() { runOnUiThread { web.loadUrl(loadedUrl) } }

        @JavascriptInterface
        fun openSettings() { runOnUiThread { this@MainActivity.openSettings() } }

        @JavascriptInterface
        fun printImage(dataUrl: String) {
            val bmp = try {
                val raw = Base64.decode(dataUrl.substringAfter(","), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(raw, 0, raw.size)
            } catch (e: Exception) { null }
            if (bmp == null) {
                runOnUiThread { toast("Slip ki image samajh nahi aayi") }
                return
            }
            runOnUiThread {
                val f = saveHistory(bmp)
                if (Printer.prefs(this@MainActivity).getBoolean("preview", true)) openPreview(f)
                else directPrint(bmp, f)
            }
        }
    }
}
