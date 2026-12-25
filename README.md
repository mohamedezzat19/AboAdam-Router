# AboAdam Router

A multi-vendor Android router discovery and administration platform.

## Version 1.0.6 — integration foundation
- Adds vendor-neutral router, client, traffic, quota, speed-limit, access-schedule, guest-Wi-Fi, and new-device event models.
- Adds a capability-based RouterAdapter contract. Integrations must advertise only features verified for the connected router model and firmware.
- Removes the hard-coded D-Link management address. Discovery probes the active IPv4 default gateway dynamically.
- Adds honest UI descriptions for new-device alerts and temporary guest Wi-Fi; these are not yet active controls.

## Planned integration phases
1. Generic local-network discovery and a persistent known-device registry.
2. New-device monitoring and notifications, with explicit monitoring controls and an Android foreground-service notification.
3. MikroTik RouterOS adapter for client lists, traffic counters, access rules, queues, quotas and schedules where supported.
4. OpenWrt adapter using authenticated management interfaces.
5. Model-specific adapters for other vendors, with a visible capability matrix.
6. Guest Wi-Fi management with a separate SSID/password, expiry, QR sharing and guest isolation only on routers that expose those controls.

## Important limitations
- Local device discovery is not the same as authenticated router administration.
- Per-device monthly usage requires reliable router counters or continuous collection; it cannot be guaranteed on every router.
- Guest Wi-Fi cannot be created universally from an Android app. The router must support a guest SSID or equivalent isolated network.
- New-device alerts require ongoing monitoring and a reliable source of connected-client information.
- MAC randomization can make a phone appear as a different device on different networks.
- Remote management requires an explicitly configured secure route such as a vendor cloud API or VPN; knowing a LAN IP is not sufficient.

The app does not guess passwords, bypass authentication, or claim unsupported controls are available. Router credentials must be supplied by the owner and stored only with Android Keystore-backed protection when persistent storage is implemented.

## Build
GitHub Actions builds a debug APK on pushes to `main`.

Package: `com.aboadam.router`
