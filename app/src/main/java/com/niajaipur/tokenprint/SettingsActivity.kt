package com.niajaipur.tokenprint

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class SettingsActivity : AppCompatActivity() {
    private lateinit var rbWifi: RadioButton
    private lateinit var rbBt: RadioButton
    private lateinit var etUrl: EditText
    private lateinit var etIp: EditText
    private lateinit var tvBt: TextView
    private lateinit var tvStatus: TextView
    private lateinit var wifiBox: LinearLayout
    private lateinit var btBox: LinearLayout
    private var btAddr = ""
    private var btName = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 16f; setPadding(0, dp(14), 0, dp(4))
    }

    private fun btn(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; setOnClickListener { onClick() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Printer Setting"
        val p = Printer.prefs(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(8), dp(16), dp(24))
        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)

        root.addView(label("Website URL"))
        etUrl = EditText(this)
        etUrl.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        etUrl.setText(p.getString("url", MainActivity.DEFAULT_URL))
        root.addView(etUrl)

        root.addView(label("Printer kaise connect hai?"))
        val rg = RadioGroup(this)
        rbWifi = RadioButton(this); rbWifi.text = "Wi-Fi / LAN"; rbWifi.id = View.generateViewId()
        rbBt = RadioButton(this); rbBt.text = "Bluetooth"; rbBt.id = View.generateViewId()
        rg.addView(rbWifi); rg.addView(rbBt)
        root.addView(rg)

        wifiBox = LinearLayout(this)
        wifiBox.orientation = LinearLayout.VERTICAL
        etIp = EditText(this)
        etIp.hint = "jaise 192.168.1.50"
        etIp.setText(p.getString("ip", ""))
        wifiBox.addView(label("Printer IP address"))
        wifiBox.addView(etIp)
        wifiBox.addView(btn("Printer apne aap dhundhein") { scan() })
        root.addView(wifiBox)

        btBox = LinearLayout(this)
        btBox.orientation = LinearLayout.VERTICAL
        btAddr = p.getString("btAddr", "") ?: ""
        btName = p.getString("btName", "") ?: ""
        tvBt = TextView(this)
        refreshBt()
        btBox.addView(label("Bluetooth printer"))
        btBox.addView(tvBt)
        btBox.addView(btn("Paired printer chunein") { pickBt() })
        root.addView(btBox)

        if (p.getString("mode", "") == "bt") rbBt.isChecked = true else rbWifi.isChecked = true
        updateBoxes()
        rg.setOnCheckedChangeListener { _, _ -> updateBoxes() }

        tvStatus = TextView(this)
        tvStatus.textSize = 15f
        tvStatus.setPadding(0, dp(12), 0, dp(4))
        root.addView(tvStatus)

        root.addView(btn("Test Print") {
            if (save()) {
                tvStatus.setTextColor(Color.DKGRAY)
                tvStatus.text = "Print ho raha hai..."
                Printer.printAsync(this, testBitmap()) { ok, msg ->
                    tvStatus.setTextColor(if (ok) Color.rgb(0, 128, 0) else Color.RED)
                    tvStatus.text = msg
                }
            }
        })
        root.addView(btn("Save karke wapas jayein") {
            if (save()) { toast("Save ho gaya"); finish() }
        })

        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    private fun refreshBt() {
        tvBt.text = if (btAddr.isEmpty()) "Abhi koi printer chuna nahi gaya" else "Chuna gaya: $btName ($btAddr)"
    }

    private fun updateBoxes() {
        wifiBox.visibility = if (rbWifi.isChecked) View.VISIBLE else View.GONE
        btBox.visibility = if (rbBt.isChecked) View.VISIBLE else View.GONE
    }

    private fun save(): Boolean {
        val mode = if (rbBt.isChecked) "bt" else "wifi"
        val ip = etIp.text.toString().trim()
        if (mode == "wifi" && ip.isEmpty()) { toast("Printer IP daalein ya auto-search karein"); return false }
        if (mode == "bt" && btAddr.isEmpty()) { toast("Bluetooth printer chunein"); return false }
        var url = etUrl.text.toString().trim()
        if (url.isNotEmpty() && !url.startsWith("http")) url = "https://" + url
        Printer.prefs(this).edit()
            .putString("mode", mode).putString("ip", ip)
            .putString("btAddr", btAddr).putString("btName", btName)
            .putString("url", url).apply()
        return true
    }

    private fun scan() {
        tvStatus.setTextColor(Color.DKGRAY)
        tvStatus.text = "Printer dhoondh rahe hain (10-20 second)..."
        Thread {
            val found = try { Scanner.scan() } catch (e: Exception) { emptyList() }
            runOnUiThread {
                if (found.isEmpty()) {
                    tvStatus.setTextColor(Color.RED)
                    tvStatus.text = "Koi printer nahi mila. Phone aur printer ek hi Wi-Fi par hone chahiye."
                } else {
                    tvStatus.text = "${found.size} printer mile"
                    if (found.size == 1) etIp.setText(found[0])
                    else AlertDialog.Builder(this)
                        .setTitle("Printer chunein")
                        .setItems(found.toTypedArray()) { _, i -> etIp.setText(found[i]) }
                        .show()
                }
            }
        }.start()
    }

    @SuppressLint("MissingPermission")
    private fun pickBt() {
        val ad = BluetoothAdapter.getDefaultAdapter()
        if (ad == null || !ad.isEnabled) { toast("Pehle Bluetooth ON karein"); return }
        val list = try { ad.bondedDevices.toList() } catch (e: Exception) { emptyList() }
        if (list.isEmpty()) {
            toast("Pehle phone ki Bluetooth settings me printer ko Pair karein")
            return
        }
        val names = list.map { (it.name ?: "?") + "\n" + it.address }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Bluetooth printer chunein")
            .setItems(names) { _, i ->
                btAddr = list[i].address
                btName = list[i].name ?: ""
                refreshBt()
            }
            .show()
    }

    private fun testBitmap(): Bitmap {
        val b = Bitmap.createBitmap(576, 260, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.WHITE)
        val pt = Paint(Paint.ANTI_ALIAS_FLAG)
        pt.color = Color.BLACK
        pt.style = Paint.Style.STROKE
        pt.strokeWidth = 4f
        c.drawRect(4f, 4f, 572f, 256f, pt)
        pt.style = Paint.Style.FILL
        pt.textAlign = Paint.Align.CENTER
        pt.isFakeBoldText = true
        pt.textSize = 56f
        c.drawText("TEST PRINT", 288f, 110f, pt)
        pt.textSize = 32f
        c.drawText("NIA JAIPUR - 80mm", 288f, 170f, pt)
        c.drawText("Box poori chaudai me ho to OK", 288f, 220f, pt)
        return b
    }
}
