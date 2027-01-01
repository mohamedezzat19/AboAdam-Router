package com.aboadam.router

import java.net.URI

/**
 * Strict, side-effect-free validation shared by router adapters and their tests.
 * Router administration is restricted to a literal private IPv4 gateway on the local network.
 */
object RouterInputValidation {
    private val colonMacPattern = Regex("(?i)(?:[0-9a-f]{2}:){5}[0-9a-f]{2}")
    private val hyphenMacPattern = Regex("(?i)(?:[0-9a-f]{2}-){5}[0-9a-f]{2}")
    fun isIpv4Address(value: String): Boolean {
        val parts = value.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.isNotEmpty() && part.length <= 3 &&
                (part == "0" || !part.startsWith("0")) &&
                part.all { it in '0'..'9' } && part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }

    fun isPrivateOrLinkLocalIpv4(value: String): Boolean {
        if (!isIpv4Address(value)) return false
        val p = value.split(".").map(String::toInt)
        return p[0] == 10 ||
            (p[0] == 172 && p[1] in 16..31) ||
            (p[0] == 192 && p[1] == 168) ||
            (p[0] == 169 && p[1] == 254)
    }

    /** Rejects non-unicast/reserved IPv4 ranges when extracting a LAN client row. */
    fun isValidRouterClientIpv4(value: String): Boolean {
        if (!isIpv4Address(value)) return false
        val firstOctet = value.substringBefore(".").toIntOrNull() ?: return false
        return firstOctet in 1..223 && firstOctet != 127
    }

    fun isValidUnicastMac(value: String): Boolean {
        if (!colonMacPattern.matches(value) && !hyphenMacPattern.matches(value)) return false
        val normalized = value.replace('-', ':').uppercase()
        val octets = normalized.split(":")
        if (octets.all { it == "00" } || octets.all { it == "FF" }) return false
        val first = octets.first().toIntOrNull(16) ?: return false
        return (first and 1) == 0
    }

    fun isValidQuotaBytes(value: Long): Boolean = value > 0

    fun isValidSpeedLimitKbps(downloadKbps: Long?, uploadKbps: Long?): Boolean {
        if (downloadKbps == null && uploadKbps == null) return false
        return listOfNotNull(downloadKbps, uploadKbps).all { it in 1L..10_000_000L }
    }

    fun isValidAccessSchedule(days: Set<Int>, startMinute: Int, endMinute: Int): Boolean =
        days.isNotEmpty() && days.all { it in 1..7 } &&
            startMinute in 0..1439 && endMinute in 0..1439 && startMinute != endMinute

    fun isAllowedRouterUrl(rawUrl: String, expectedGateway: String): Boolean {
        if (!isPrivateOrLinkLocalIpv4(expectedGateway)) return false
        return try {
            val uri = URI(rawUrl)
            val scheme = uri.scheme?.lowercase()
            scheme in setOf("http", "https") &&
                uri.rawUserInfo == null &&
                uri.host == expectedGateway &&
                uri.rawAuthority?.endsWith(":") != true &&
                (uri.port == -1 || uri.port in 1..65535) &&
                uri.rawFragment == null &&
                uri.rawQuery == null
        } catch (_: Exception) {
            false
        }
    }
}
