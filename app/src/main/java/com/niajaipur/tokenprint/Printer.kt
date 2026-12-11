package com.niajaipur.tokenprint

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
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
        if (mode.isEmpty()) {
            h.post { cb(false, "Printer set nahi hai") }
            return
        }
        Thread {
            try {
                if (mode == "wifi") viaWifi(p.getString("ip", "") ?: "", bmp)
                else viaBluetooth(p.getString("btAddr", "") ?: "", bmp)
                h.post { cb(true, "Print bhej diya gaya \u2705") }
            } catch (e: Exception) {
                val m = e.message ?: e.javaClass.simpleName
                h.post { cb(false, "Printer se connect/print nahi hua: " + m) }
            }
        }.start()
    }

    fun viaWifi(ip: String, bmp: Bitmap, port: Int = 9100) {
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, port), 5000)
            EscPos.write(s.getOutputStream(), bmp)
            Thread.sleep(300)
        }
    }

    @SuppressLint("MissingPermission")
    fun viaBluetooth(address: String, bmp: Bitmap) {
        val ad = BluetoothAdapter.getDefaultAdapter() ?: throw Exception("Bluetooth nahi hai")
        if (!ad.isEnabled) throw Exception("Bluetooth ON karein")
        val dev = ad.getRemoteDevice(address)
        ad.cancelDiscovery()
        val sock = dev.createRfcommSocketToServiceRecord(SPP)
        try {
            sock.connect()
            EscPos.write(sock.outputStream, bmp)
            Thread.sleep(800)
        } finally {
            try { sock.close() } catch (e: Exception) {}
        }
    }
}
