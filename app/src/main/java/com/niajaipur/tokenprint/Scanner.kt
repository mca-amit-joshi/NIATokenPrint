package com.niajaipur.tokenprint

import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Collections
import java.util.concurrent.Callable
import java.util.concurrent.Executors

object Scanner {
    private fun prefix(): String? {
        val en = NetworkInterface.getNetworkInterfaces() ?: return null
        for (ni in en) {
            if (!ni.isUp || ni.isLoopback) continue
            for (a in ni.inetAddresses) {
                if (a is Inet4Address && a.isSiteLocalAddress) {
                    val h = a.hostAddress ?: continue
                    return h.substringBeforeLast('.')
                }
            }
        }
        return null
    }

    fun scan(): List<String> {
        val pre = prefix() ?: return emptyList()
        val found = Collections.synchronizedList(mutableListOf<String>())
        val pool = Executors.newFixedThreadPool(64)
        val tasks = (1..254).map { i ->
            Callable<Unit> {
                try {
                    Socket().use { s ->
                        s.connect(InetSocketAddress("$pre.$i", 9100), 500)
                        found.add("$pre.$i")
                    }
                } catch (e: Exception) {
                }
                Unit
            }
        }
        pool.invokeAll(tasks)
        pool.shutdown()
        return found.sorted()
    }
}
