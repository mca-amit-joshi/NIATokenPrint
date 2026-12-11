package com.niajaipur.tokenprint

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    companion object {
        // Website URL baad me app ke "Printer" setting se bhi badal sakte hain
        const val DEFAULT_URL = "https://YOUR-SITE.example/register.php"
    }

    private lateinit var web: WebView
    private var loadedUrl = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val gear = Button(this)
        gear.text = "\u2699 Printer"
        gear.textSize = 12f
        gear.alpha = 0.85f
        gear.setOnClickListener { openSettings() }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END)
        val m = (12 * resources.displayMetrics.density).toInt()
        lp.setMargins(0, 0, m, m)
        root.addView(gear, lp)
        setContentView(root)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(Bridge(), "Android")

        if ((Printer.prefs(this).getString("mode", "") ?: "").isEmpty()) openSettings()
    }

    override fun onResume() {
        super.onResume()
        val u = Printer.prefs(this).getString("url", DEFAULT_URL) ?: DEFAULT_URL
        if (u != loadedUrl) { loadedUrl = u; web.loadUrl(u) }
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun showResult(ok: Boolean, msg: String) {
        if (ok) toast(msg) else AlertDialog.Builder(this)
            .setTitle("Print nahi hua")
            .setMessage(msg + "\n\nPrinter setting check karein.")
            .setPositiveButton("Setting") { _, _ -> openSettings() }
            .setNegativeButton("OK", null)
            .show()
        web.evaluateJavascript(
            "window.onPrintResult&&window.onPrintResult(" + ok + "," + JSONObject.quote(msg) + ")", null)
    }

    inner class Bridge {
        @JavascriptInterface
        fun isApp(): Boolean = true

        @JavascriptInterface
        fun openSettings() { runOnUiThread { this@MainActivity.openSettings() } }

        @JavascriptInterface
        fun printImage(dataUrl: String) {
            runOnUiThread { toast("Print bhej rahe hain...") }
            val bmp = try {
                val raw = Base64.decode(dataUrl.substringAfter(","), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(raw, 0, raw.size)
            } catch (e: Exception) { null }
            if (bmp == null) {
                runOnUiThread { showResult(false, "Image samajh nahi aayi") }
                return
            }
            runOnUiThread {
                Printer.printAsync(this@MainActivity, bmp) { ok, msg -> showResult(ok, msg) }
            }
        }
    }
}
