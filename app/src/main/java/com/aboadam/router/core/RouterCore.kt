package com.aboadam.router.core

/**
 * Vendor-neutral contract for router integrations.
 * Implementations must advertise only operations verified for the connected model/firmware.
 */
enum class RouterFeature {
    ROUTER_INFO, CLIENT_LIST, CLIENT_TRAFFIC, TRAFFIC_COUNTERS,
    DEVICE_BLOCKING, SPEED_LIMITS, DATA_QUOTAS, ACCESS_SCHEDULES,
    WIFI_SETTINGS, GUEST_WIFI, GUEST_ISOLATION, REBOOT,
    CONFIG_BACKUP, CONFIG_RESTORE, FIREWALL, DHCP_DNS
}

enum class ConnectionSecurity { LOCAL_PLAINTEXT, TLS, HTTPS, UNKNOWN }

data class RouterIdentity(
    val gatewayIp: String,
    val vendor: String? = null,
    val model: String? = null,
    val firmware: String? = null,
    val integrationId: String = "generic"
)

data class RouterCapabilities(
    val features: Set<RouterFeature>,
    val notes: Map<RouterFeature, String> = emptyMap()
) {
    fun supports(feature: RouterFeature): Boolean = feature in features
}

data class RouterClient(
    val ipAddress: String,
    val macAddress: String? = null,
    val hostname: String? = null,
    val vendor: String? = null,
    val connectionType: String? = null,
    val isOnline: Boolean = true,
    val isKnown: Boolean = false,
    val firstSeenEpochMs: Long? = null,
    val lastSeenEpochMs: Long? = null
)

data class TrafficCounters(
    val rxBytes: Long,
    val txBytes: Long,
    val sampledAtEpochMs: Long,
    val source: String
)

data class DeviceQuota(
    val deviceMac: String,
    val limitBytes: Long,
    val period: QuotaPeriod,
    val resetAtEpochMs: Long? = null
)

enum class QuotaPeriod { DAILY, WEEKLY, MONTHLY }

data class DeviceSpeedLimit(
    val deviceMac: String,
    val downloadKbps: Long?,
    val uploadKbps: Long?
)

data class DeviceAccessSchedule(
    val deviceMac: String,
    val daysOfWeek: Set<Int>,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val enabled: Boolean = true
)

data class GuestWifiConfig(
    val enabled: Boolean,
    val ssid: String,
    val password: String? = null,
    val expiresAtEpochMs: Long? = null,
    val isolateGuests: Boolean = true
)

data class NewDeviceEvent(
    val client: RouterClient,
    val detectedAtEpochMs: Long
)

/**
 * Credentials are supplied at runtime by the owner and must never be logged.
 * Store persistent secrets only using Android Keystore-backed encryption.
 */
interface RouterAdapter {
    val identity: RouterIdentity
    val capabilities: RouterCapabilities
    val security: ConnectionSecurity

    suspend fun authenticate(username: String, password: CharArray): Boolean
    suspend fun getClients(): List<RouterClient>
    suspend fun getTraffic(macAddress: String): TrafficCounters?
    suspend fun setDeviceBlocked(macAddress: String, blocked: Boolean)
    suspend fun setSpeedLimit(limit: DeviceSpeedLimit)
    suspend fun setQuota(quota: DeviceQuota)
    suspend fun setAccessSchedule(schedule: DeviceAccessSchedule)
    suspend fun getGuestWifi(): GuestWifiConfig?
    suspend fun configureGuestWifi(config: GuestWifiConfig)
    suspend fun reboot()
}

/** A feature is usable only when the selected adapter explicitly advertises it. */
fun RouterAdapter.requireFeature(feature: RouterFeature) {
    check(capabilities.supports(feature)) {
        "This router integration does not support $feature"
    }
}
