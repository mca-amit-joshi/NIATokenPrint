package com.niajaipur.tokenprint

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class SettingsActivity : AppCompatActivity() {
    private lateinit var rbWifi: RadioButton
    private lateinit var rbBt: RadioButton
    private lateinit var rbNone: RadioButton
    private lateinit var etUrl: EditText
    private lateinit var etIp: EditText
    private lateinit var tvBt: TextView
    private lateinit var tvStatus: TextView
    private lateinit var wifiBox: LinearLayout
    private lateinit var btBox: LinearLayout
    private lateinit var spPaper: Spinner
    private lateinit var spCopies: Spinner
    private lateinit var spFeed: Spinner
    private lateinit var sbScale: SeekBar
    private lateinit var sbDark: SeekBar
    private lateinit var tvScale: TextView
    private lateinit var tvDark: TextView
    private lateinit var swCut: Switch
    private lateinit var swPreview: Switch
    private var btAddr = ""
    private var btName = ""
    private val paperKeys = listOf("80", "72", "58")
    private val paperNames = listOf("80 mm (standard)", "72 mm", "58 mm (chhota)")

    private fun spinner(items: List<String>, sel: Int): Spinner {
        val s = Spinner(this)
        s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        s.setSelection(sel.coerceIn(0, items.size - 1))
        return s
    }

    private fun seekListener(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { onChange(p) }
        override fun onStartTrackingTouch(sb: SeekBar?) {}
        override fun onStopTrackingTouch(sb: SeekBar?) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = Printer.prefs(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.addView(Ui.header(this, "Printer & Page Setting", "NIA Jaipur \u2022 Token Print"))
        val sv = ScrollView(this)
        root.addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        val pad = Ui.dp(this, 12)
        body.setPadding(pad, pad, pad, pad * 2)
        sv.addView(body)
        setContentView(root)

        val cWeb = Ui.card(this, "Website")
        cWeb.addView(Ui.label(this, "Website URL"))
        etUrl = Ui.edit(this, "https://...")
        etUrl.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        etUrl.setText(p.getString("url", MainActivity.DEFAULT_URL))
        cWeb.addView(etUrl)
        body.addView(cWeb, Ui.params(this))

        val cCon = Ui.card(this, "Printer Connection")
        val rg = RadioGroup(this)
        rbWifi = RadioButton(this); rbWifi.text = "Wi-Fi / LAN"; rbWifi.id = View.generateViewId()
        rbBt = RadioButton(this); rbBt.text = "Bluetooth"; rbBt.id = View.generateViewId()
        rbNone = RadioButton(this); rbNone.text = "Printer nahi - sirf Preview / PDF"; rbNone.id = View.generateViewId()
        rg.addView(rbWifi); rg.addView(rbBt); rg.addView(rbNone)
        cCon.addView(rg)

        wifiBox = LinearLayout(this)
        wifiBox.orientation = LinearLayout.VERTICAL
        wifiBox.addView(Ui.label(this, "Printer IP address"))
        etIp = Ui.edit(this, "jaise 192.168.1.50")
        etIp.setText(p.getString("ip", ""))
        wifiBox.addView(etIp)
        wifiBox.addView(Ui.button(this, "Printer apne aap dhundhein", false) { scan() }, Ui.params(this, 8))
        cCon.addView(wifiBox)

        btBox = LinearLayout(this)
        btBox.orientation = LinearLayout.VERTICAL
        btAddr = p.getString("btAddr", "") ?: ""
        btName = p.getString("btName", "") ?: ""
        tvBt = TextView(this)
        tvBt.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4))
        refreshBt()
        btBox.addView(tvBt)
        btBox.addView(Ui.button(this, "Paired printer chunein", false) { pickBt() }, Ui.params(this, 4))
        cCon.addView(btBox)

        cCon.addView(Ui.button(this, "Connection check karein", false) {
            if (save()) {
                setStatus(null, "Check ho raha hai...")
                Printer.check(this) { ok, msg -> setStatus(ok, msg) }
            }
        }, Ui.params(this, 10))
        tvStatus = TextView(this)
        tvStatus.textSize = 14f
        tvStatus.setPadding(0, Ui.dp(this, 8), 0, 0)
        cCon.addView(tvStatus)
        body.addView(cCon, Ui.params(this, 12))

        val cPage = Ui.card(this, "Page Setup")
        cPage.addView(Ui.label(this, "Paper size"))
        spPaper = spinner(paperNames, paperKeys.indexOf(p.getString("paper", "80")).coerceAtLeast(0))
        cPage.addView(spPaper)

        tvScale = Ui.label(this, "")
        cPage.addView(tvScale)
        sbScale = SeekBar(this)
        sbScale.max = 60
        sbScale.progress = p.getInt("scale", 100).coerceIn(40, 100) - 40
        sbScale.setOnSeekBarChangeListener(seekListener { tvScale.text = "Slip ka size (scale): " + (it + 40) + " %" })
        tvScale.text = "Slip ka size (scale): " + (sbScale.progress + 40) + " %"
        cPage.addView(sbScale)

        tvDark = Ui.label(this, "")
        cPage.addView(tvDark)
        sbDark = SeekBar(this)
        sbDark.max = 120
        sbDark.progress = p.getInt("dark", 140).coerceIn(80, 200) - 80
        sbDark.setOnSeekBarChangeListener(seekListener { tvDark.text = "Print kaala-pan (darkness): " + (it + 80) })
        tvDark.text = "Print kaala-pan (darkness): " + (sbDark.progress + 80)
        cPage.addView(sbDark)

        cPage.addView(Ui.label(this, "Copies"))
        spCopies = spinner((1..5).map { it.toString() }, p.getInt("copies", 1) - 1)
        cPage.addView(spCopies)

        cPage.addView(Ui.label(this, "Print ke baad khali line (feed)"))
        spFeed = spinner((0..10).map { it.toString() }, p.getInt("feed", 4))
        cPage.addView(spFeed)

        swCut = Switch(this)
        swCut.text = "Print ke baad paper kaatein (auto cut)"
        swCut.isChecked = p.getBoolean("cut", true)
        cPage.addView(swCut, Ui.params(this, 12))

        swPreview = Switch(this)
        swPreview.text = "Print se pehle Preview dikhayein"
        swPreview.isChecked = p.getBoolean("preview", true)
        cPage.addView(swPreview, Ui.params(this, 8))
        body.addView(cPage, Ui.params(this, 12))

        body.addView(Ui.button(this, "Test Print", false) {
            if (save()) {
                setStatus(null, "Test print ho raha hai...")
                val bmp = PageSetup.apply(this, testBitmap())
                Printer.printAsync(this, bmp) { ok, msg -> setStatus(ok, msg) }
            }
        }, Ui.params(this, 14))
        body.addView(Ui.button(this, "Save karke wapas jayein") {
            if (save()) { Toast.makeText(this, "Save ho gaya", Toast.LENGTH_SHORT).show(); finish() }
        }, Ui.params(this, 8))

        when (p.getString("mode", "")) {
            "bt" -> rbBt.isChecked = true
            "none" -> rbNone.isChecked = true
            else -> rbWifi.isChecked = true
        }
        updateBoxes()
        rg.setOnCheckedChangeListener { _, _ -> updateBoxes() }

        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    private fun setStatus(ok: Boolean?, msg: String) {
        tvStatus.setTextColor(when (ok) {
            true -> Color.rgb(0, 128, 0)
            false -> Color.rgb(200, 30, 30)
            else -> Color.DKGRAY
        })
        tvStatus.text = "\u25CF " + msg
    }

    private fun refreshBt() {
        tvBt.text = if (btAddr.isEmpty()) "Abhi koi printer chuna nahi gaya" else "Chuna gaya: $btName ($btAddr)"
    }

    private fun updateBoxes() {
        wifiBox.visibility = if (rbWifi.isChecked) View.VISIBLE else View.GONE
        btBox.visibility = if (rbBt.isChecked) View.VISIBLE else View.GONE
    }

    private fun save(): Boolean {
        val mode = if (rbBt.isChecked) "bt" else if (rbNone.isChecked) "none" else "wifi"
        val ip = etIp.text.toString().trim()
        if (mode == "wifi" && ip.isEmpty()) { toast("Printer IP daalein ya auto-search karein"); return false }
        if (mode == "bt" && btAddr.isEmpty()) { toast("Bluetooth printer chunein"); return false }
        var url = etUrl.text.toString().trim()
        if (url.isNotEmpty() && !url.startsWith("http")) url = "https://" + url
        Printer.prefs(this).edit()
            .putString("mode", mode).putString("ip", ip)
            .putString("btAddr", btAddr).putString("btName", btName)
            .putString("url", url)
            .putString("paper", paperKeys[spPaper.selectedItemPosition])
            .putInt("scale", sbScale.progress + 40)
            .putInt("dark", sbDark.progress + 80)
            .putInt("copies", spCopies.selectedItemPosition + 1)
            .putInt("feed", spFeed.selectedItemPosition)
            .putBoolean("cut", swCut.isChecked)
            .putBoolean("preview", swPreview.isChecked)
            .putBoolean("asked", true)
            .apply()
        return true
    }

    private fun scan() {
        setStatus(null, "Printer dhoondh rahe hain (10-20 second)...")
        Thread {
            val found = try { Scanner.scan() } catch (e: Exception) { emptyList() }
            runOnUiThread {
                if (found.isEmpty()) {
                    setStatus(false, "Koi printer nahi mila. Phone aur printer ek hi Wi-Fi par hone chahiye.")
                } else {
                    setStatus(true, "" + found.size + " printer mile")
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
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
            toast("Bluetooth permission Allow karein, phir dobara dabayein")
            return
        }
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
        c.drawText("NIA JAIPUR", 288f, 170f, pt)
        c.drawText("Box poori chaudai me ho to OK", 288f, 220f, pt)
        return b
    }
}
