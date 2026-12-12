package com.niajaipur.tokenprint

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

object Printer {
    private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun printAsync(ctx: Context, bmp: Bitmap, cb: (Boolean, String) -> Unit) {
        val h = Handler(Looper.getMainLooper())
        val p = prefs(ctx)
        val mode = p.getString("mode", "") ?: ""
        if (mode.isEmpty() || mode == "none") {
            h.post { cb(false, "Printer chuna nahi gaya (abhi sirf Preview/PDF mode hai)") }
            return
        }
        val copies = p.getInt("copies", 1).coerceIn(1, 5)
        val th = p.getInt("dark", 140)
        val feed = p.getInt("feed", 4)
        val cut = p.getBoolean("cut", true)
        val write: (OutputStream) -> Unit = { o ->
            for (i in 1..copies) {
                EscPos.write(o, bmp, th, feed, cut)
                if (i < copies) Thread.sleep(500)
            }
        }
        Thread {
            try {
                if (mode == "wifi") viaWifi(p.getString("ip", "") ?: "", write)
                else viaBluetooth(p.getString("btAddr", "") ?: "", write)
                h.post { cb(true, "Print bhej diya gaya") }
            } catch (e: Exception) {
                val m = e.message ?: e.javaClass.simpleName
                h.post { cb(false, "Printer se connect/print nahi hua: " + m) }
            }
        }.start()
    }

    private fun viaWifi(ip: String, write: (OutputStream) -> Unit) {
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, 9100), 5000)
            write(s.getOutputStream())
            Thread.sleep(2000)
        }
    }

    @SuppressLint("MissingPermission")
    private fun viaBluetooth(address: String, write: (OutputStream) -> Unit) {
        val ad = BluetoothAdapter.getDefaultAdapter() ?: throw Exception("Bluetooth nahi hai")
        if (!ad.isEnabled) throw Exception("Bluetooth ON karein")
        val dev = ad.getRemoteDevice(address)
        val sock = dev.createRfcommSocketToServiceRecord(SPP)
        try {
            sock.connect()
            write(sock.outputStream)
            Thread.sleep(3000)
        } finally {
            try { sock.close() } catch (e: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    fun check(ctx: Context, cb: (Boolean, String) -> Unit) {
        val h = Handler(Looper.getMainLooper())
        val p = prefs(ctx)
        val mode = p.getString("mode", "") ?: ""
        if (mode.isEmpty() || mode == "none") {
            h.post { cb(false, "Printer chuna nahi gaya (sirf Preview/PDF)") }
            return
        }
        Thread {
            var ok = false
            var msg: String
            try {
                if (mode == "wifi") {
                    val ip = p.getString("ip", "") ?: ""
                    Socket().use { it.connect(InetSocketAddress(ip, 9100), 1500) }
                    ok = true
                    msg = "Printer connected (" + ip + ")"
                } else {
                    val ad = BluetoothAdapter.getDefaultAdapter()
                    val addr = p.getString("btAddr", "") ?: ""
                    if (ad == null || !ad.isEnabled) {
                        msg = "Bluetooth band hai"
                    } else if (ad.bondedDevices.none { it.address == addr }) {
                        msg = "Bluetooth printer paired nahi hai"
                    } else {
                        ok = true
                        msg = "Bluetooth printer ready (" + (p.getString("btName", "") ?: "") + ")"
                    }
                }
            } catch (e: SecurityException) {
                msg = "Bluetooth permission Allow nahi hai (App info > Permissions > Nearby devices)"
            } catch (e: Exception) {
                msg = "Printer range me nahi ya band hai"
            }
            h.post { cb(ok, msg) }
        }.start()
    }
}
