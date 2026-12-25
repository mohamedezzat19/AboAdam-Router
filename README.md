# AboAdam Router

A multi-vendor Android router discovery and administration platform.

## Version 1.0.7 — local device discovery foundation
- Adds a bounded IPv4 local-subnet scanner using reachability probes and the Android ARP neighbour cache where accessible.
- Shows discovered IP addresses, available MAC addresses and reverse host names when returned by the network.
- Stores a local known-device baseline and flags newly observed devices on subsequent manual scans.
- Posts an Android notification for newly observed devices when notification permission is granted.
- The first scan establishes the baseline; it does not label every existing device as new.
- Scans at most 512 host addresses per pass to avoid unbounded scans on large subnets.

## Version 1.0.6 — integration foundation
- Adds vendor-neutral router, client, traffic, quota, speed-limit, access-schedule, guest-Wi-Fi, and new-device event models.
- Adds a capability-based RouterAdapter contract.
- Removes the hard-coded D-Link management address. Discovery probes the active IPv4 default gateway dynamically.

## Planned integration phases
1. Improve device inventory using authenticated router client tables.
2. Add opt-in background monitoring with a visible foreground-service notification and reliable new-device alerts.
3. MikroTik RouterOS adapter for client lists, traffic counters, access rules, queues, quotas and schedules where supported.
4. OpenWrt adapter using authenticated management interfaces.
5. Model-specific adapters for other vendors, with a visible capability matrix.
6. Guest Wi-Fi management with separate SSID/password, expiry, QR sharing and guest isolation only on routers that expose those controls.

## Important limitations
- Local subnet probing can miss devices that block ICMP/TCP probes; the ARP neighbour cache is restricted on some Android versions. Authenticated router client lists are more reliable.
- New-device notifications in this version occur after a manual scan and after the initial baseline exists. Continuous background monitoring is not implemented yet.
- Per-device monthly usage requires reliable router counters or continuous collection; it cannot be guaranteed on every router.
- Guest Wi-Fi requires router support for a guest SSID or equivalent isolated network.
- MAC randomization can make a phone appear as a different device on different networks.
- Remote management requires an explicitly configured secure route such as a vendor cloud API or VPN.

The app does not guess passwords, bypass authentication, or claim unsupported controls are available. Router credentials must be supplied by the owner and stored only with Android Keystore-backed protection when persistent storage is implemented.

## Build
GitHub Actions builds a debug APK on pushes to `main`.

Package: `com.aboadam.router`
