package com.niajaipur.tokenprint

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.Menu
import android.view.MenuItem
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    // TODO: apni website ka URL yahan daalein
    private val siteUrl = "https://pro.niagoldenjubilee.com/register.php"

    private lateinit var web: WebView
    private val prefs by lazy { getSharedPreferences("cfg", Context.MODE_PRIVATE) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl(siteUrl)
        ensureBtPermission()
        if (prefs.getString("mode", "").isNullOrEmpty()) setupDialog()
    }

    private fun ensureBtPermission() {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
        }
    }

    private fun setupDialog() {
        val cur = when (prefs.getString("mode", "")) {
            "wifi" -> "Abhi: Wi-Fi " + prefs.getString("ip", "")
            "bt" -> "Abhi: Bluetooth " + prefs.getString("btName", "")
            else -> "Printer connection chunein"
        }
        AlertDialog.Builder(this)
            .setTitle(cur)
            .setItems(arrayOf("Wi-Fi / LAN (IP)", "Bluetooth (Paired printer)")) { _, i ->
                if (i == 0) askIp() else pickBluetooth()
            }
            .show()
    }

    private fun askIp() {
        val et = EditText(this)
        et.hint = "192.168.1.50"
        et.setText(prefs.getString("ip", ""))
        AlertDialog.Builder(this)
            .setTitle("Printer IP address")
            .setView(et)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putString("mode", "wifi")
                    .putString("ip", et.text.toString().trim()).apply()
                toast("Wi-Fi printer set")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @SuppressLint("MissingPermission")
    private fun pickBluetooth() {
        ensureBtPermission()
        val ad = BluetoothAdapter.getDefaultAdapter()
        if (ad == null || !ad.isEnabled) { toast("Bluetooth ON karein"); return }
        val list = try { ad.bondedDevices.toList() } catch (e: Exception) { emptyList() }
        if (list.isEmpty()) {
            toast("Pehle phone ki Bluetooth settings me printer ko Pair karein")
            return
        }
        val names = list.map { (it.name ?: "?") + "\n" + it.address }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Bluetooth printer chunein")
            .setItems(names) { _, i ->
                prefs.edit().putString("mode", "bt")
                    .putString("btAddr", list[i].address)
                    .putString("btName", list[i].name ?: "").apply()
                toast("Bluetooth printer set: " + list[i].name)
            }
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "Printer Setup")
        menu.add(0, 2, 1, "Reload")
        menu.add(0, 3, 2, "Test Print")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> setupDialog()
            2 -> web.reload()
            3 -> web.evaluateJavascript(
                "(function(){var c=document.createElement('canvas');c.width=576;c.height=200;" +
                "var x=c.getContext('2d');x.fillStyle='#fff';x.fillRect(0,0,576,200);" +
                "x.fillStyle='#000';x.font='bold 60px Arial';x.fillText('TEST PRINT',90,120);" +
                "Android.printImage(c.toDataURL('image/png'));})()", null)
        }
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun toast(msg: String) = runOnUiThread {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    inner class Bridge {
        @JavascriptInterface
        fun isApp(): Boolean = true

        @JavascriptInterface
        fun printImage(dataUrl: String) {
            val mode = prefs.getString("mode", "") ?: ""
            if (mode.isEmpty()) {
                toast("Pehle Printer Setup karein")
                runOnUiThread { setupDialog() }
                return
            }
            Thread {
                try {
                    val raw = Base64.decode(dataUrl.substringAfter(","), Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                    if (mode == "wifi") Printer.viaWifi(prefs.getString("ip", "") ?: "", bmp)
                    else Printer.viaBluetooth(prefs.getString("btAddr", "") ?: "", bmp)
                } catch (e: Exception) {
                    toast("Print error: " + e.message)
                }
            }.start()
        }
    }
}
