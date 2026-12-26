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
 * Conservative LAN discovery:
 * - Scans at most the phone's /24 segment (never an arbitrary first 512 IPs).
 * - A device must answer a real TCP connection or have a complete ARP entry with a valid MAC.
 * - Incomplete/zero-MAC ARP rows and unresponsive sequential IPs are never displayed.
 */
suspend fun discoverLocalDevices(
    context: Context,
    localIp: String,
    gateway: String,
    netmask: String
): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
    val local = ipv4ToLong(localIp) ?: return@withContext emptyList()
    val mask = ipv4ToLong(netmask) ?: return@withContext emptyList()
    val prefix = java.lang.Long.bitCount(mask)
    if (prefix !in 1..32) return@withContext emptyList()

    val actualNetwork = local and mask
    val actualBroadcast = actualNetwork or (mask.inv() and 0xffffffffL)
    // On unusually large LANs, inspect only the /24 containing this phone.
    val scanMask = if (prefix < 24) 0xffffff00L else mask
    val network = local and scanMask
    val broadcast = network or (scanMask.inv() and 0xffffffffL)
    val first = maxOf(network + 1, actualNetwork + 1)
    val last = minOf(broadcast - 1, actualBroadcast - 1)
    if (last < first || last - first > 254) return@withContext emptyList()

    val targets = (first..last).map(::longToIpv4)
        .filter { it != localIp && it != gateway && !it.endsWith(".0") && !it.endsWith(".255") }

    val arp = readCompleteArpTable().filterKeys { it in targets }
    val semaphore = Semaphore(24)
    val active = coroutineScope {
        targets.map { ip ->
            async {
                semaphore.withPermit {
                    if (hasOpenTcpPort(ip)) ip else null
                }
            }
        }.awaitAll().filterNotNull()
    }
    // A successful TCP connection alone is not proof of a distinct device:
    // routers, proxies, security appliances, and network services can answer
    // across large address ranges. Probe first to refresh neighbor discovery,
    // then count only addresses with a complete, non-zero hardware MAC.
    val verifiedArp = readCompleteArpTable().filterKeys { it in targets }
    verifiedArp.map { (ip, mac) ->
        DiscoveredDevice(ip, mac, null, true)
    }.sortedBy { ipv4ToLong(it.ipAddress) ?: 0L }
}

private fun hasOpenTcpPort(ip: String): Boolean =
    DEVICE_PROBE_PORTS.any { port ->
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), 280)
                socket.isConnected && !socket.isClosed
            }
        }.getOrDefault(false)
    }

private fun readCompleteArpTable(): Map<String, String> = runCatching {
    File("/proc/net/arp").readLines().drop(1).mapNotNull { line ->
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size >= 4 &&
            parts[2] == "0x2" &&
            parts[3].matches(Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")) &&
            parts[3] != "00:00:00:00:00:00"
        ) parts[0] to parts[3].uppercase() else null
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
        // An empty or failed scan is not a trustworthy first baseline. In particular,
        // do not let a temporary Wi-Fi interruption make every device look new later.
        if (devices.isEmpty()) return emptyList()

        val validDevices = devices.filter { device ->
            device.macAddress?.matches(Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")) == true &&
                device.macAddress != "00:00:00:00:00:00"
        }.distinctBy { it.macAddress!!.lowercase() }

        if (validDevices.isEmpty()) return emptyList()

        val known = prefs.getStringSet("known_keys", emptySet()).orEmpty().toMutableSet()
        val hadBaseline = prefs.getBoolean("baseline_created", false)
        val classified = validDevices.map { device ->
            val key = device.macAddress!!.lowercase()
            val isNew = hadBaseline && key !in known
            known.add(key)
            device.copy(isNew = isNew)
        }
        // Commit the baseline only after at least one real MAC-identified device
        // has been observed. The first valid scan seeds the list without alerts.
        prefs.edit().putStringSet("known_keys", known).putBoolean("baseline_created", true).apply()
        return classified
    }
}
