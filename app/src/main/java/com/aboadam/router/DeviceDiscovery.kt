package com.aboadam.router

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class DiscoveredDevice(
    val ipAddress: String,
    val macAddress: String?,
    val hostname: String?,
    val isOnline: Boolean = true,
    val isNew: Boolean = false
)

private val DEVICE_PROBE_PORTS = listOf(80, 443, 22, 554, 8080, 5555)

/**
 * Bounded local-subnet discovery. It never leaves the active IPv4 subnet.
 * A device is reported when it answers ICMP/TCP or appears in the ARP neighbour cache.
 * Some Android builds restrict neighbour-cache access and many devices block probes.
 */
suspend fun discoverLocalDevices(
    context: Context,
    localIp: String,
    gateway: String,
    netmask: String
): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
    val local = ipv4ToLong(localIp) ?: return@withContext emptyList()
    val mask = ipv4ToLong(netmask) ?: return@withContext emptyList()
    val network = local and mask
    val broadcast = network or (mask.inv() and 0xffffffffL)
    val hostCount = broadcast - network - 1
    if (hostCount <= 0) return@withContext emptyList()

    // Avoid scanning unusually large LANs from a phone in one pass.
    val targets = if (hostCount <= 512) {
        (network + 1 until broadcast).map(::longToIpv4).filter { it != localIp && it != gateway }
    } else {
        val start = network + 1
        val end = minOf(broadcast, start + 512)
        (start until end).map(::longToIpv4).filter { it != localIp && it != gateway }
    }

    val arpBefore = readArpTable()
    val semaphore = Semaphore(32)
    val active = coroutineScope {
        targets.map { ip ->
            async {
                semaphore.withPermit {
                    if (responds(ip)) ip else null
                }
            }
        }.awaitAll().filterNotNull()
    }
    val arpAfter = readArpTable()
    val allIps = (active + arpBefore.keys + arpAfter.keys).toSet()
    allIps.map { ip ->
        val mac = arpAfter[ip] ?: arpBefore[ip]
        val host = runCatching { InetAddress.getByName(ip).canonicalHostName }
            .getOrNull()?.takeIf { it.isNotBlank() && it != ip }
        DiscoveredDevice(ip, mac, host, true)
    }.sortedWith(compareBy<DiscoveredDevice> { it.ipAddress != gateway }.thenBy { ipv4ToLong(it.ipAddress) ?: 0L })
}

private fun responds(ip: String): Boolean {
    val reachable = runCatching { InetAddress.getByName(ip).isReachable(220) }.getOrDefault(false)
    if (reachable) return true
    return DEVICE_PROBE_PORTS.any { port ->
        runCatching {
            Socket().use { it.connect(InetSocketAddress(ip, port), 180) }
            true
        }.getOrDefault(false)
    }
}

private fun readArpTable(): Map<String, String> = runCatching {
    File("/proc/net/arp").readLines().drop(1).mapNotNull { line ->
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size >= 4 && parts[3].matches(Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")) && parts[3] != "00:00:00:00:00:00") {
            parts[0] to parts[3].uppercase()
        } else null
    }.toMap()
}.getOrDefault(emptyMap())

private fun ipv4ToLong(value: String): Long? {
    val parts = value.split(".")
    if (parts.size != 4) return null
    val octets = parts.map { it.toIntOrNull()?.takeIf { n -> n in 0..255 } ?: return null }
    return octets.fold(0L) { acc, part -> (acc shl 8) or part.toLong() }
}

private fun longToIpv4(value: Long): String =
    (24 downTo 0 step 8).joinToString(".") { ((value shr it) and 255).toString() }

/** Persistent registry used to distinguish first-seen devices from previously known ones. */
class KnownDeviceRegistry(context: Context) {
    private val prefs = context.getSharedPreferences("known_network_devices", Context.MODE_PRIVATE)

    fun classifyAndRemember(devices: List<DiscoveredDevice>): List<DiscoveredDevice> {
        val known = prefs.getStringSet("known_keys", emptySet()).orEmpty().toMutableSet()
        val hadBaseline = prefs.getBoolean("baseline_created", false)
        val classified = devices.map { device ->
            val key = device.macAddress?.lowercase() ?: "ip:\${device.ipAddress}"
            val isNew = hadBaseline && key !in known
            known.add(key)
            device.copy(isNew = isNew)
        }
        prefs.edit().putStringSet("known_keys", known).putBoolean("baseline_created", true).apply()
        return classified
    }
}
