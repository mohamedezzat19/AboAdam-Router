# AboAdam Router — Version 1.0.19

## Version 1.0.19 — router connection transparency
- Shows the router administration page protocol and warns when the detected page uses unencrypted HTTP.
- Lists the common management ports that responded during discovery.
- Clarifies that vendor detection is a fingerprint-based estimate and does not claim an exact model from a web-page title.
- These are diagnostic observations only; they do not imply that login, blocking, speed limits, guest Wi-Fi, or other controls are supported on the detected router.


## Version 1.0.16 — interface polish
- Refreshes the Arabic RTL dashboard with a more consistent premium dark theme.
- Adds distinct accent colors and icon tiles for Devices, Router, Protection and Reports.
- Refines the fixed bottom navigation selected states and visual hierarchy.
- Keeps the compact device popup behavior: a vertical list for small results and a two-column grid for larger lists.
- No router-control capability is claimed by this UI update; controls remain dependent on verified router integrations.

# AboAdam Router

## Version 1.0.11 — MikroTik interface counters
- Reads read-only per-interface byte counters (`rx-byte`, `tx-byte`) with interface name, type and running state.
- These are cumulative interface totals since router startup or last counter reset; they are not per-device or monthly usage. Device-level accounting needs per-client queue/accounting counters and periodic collection, and is not claimed by this build.



A multi-vendor Android router discovery and administration platform.

## Version 1.0.9 — initial MikroTik read-only integration\n- Adds an owner-entered RouterOS API connection form using the discovered gateway as a starting value.\n- Reads system identity/resource information, DHCP leases and ARP entries after successful authentication.\n- This build uses local TCP API port 8728 only; credentials are sent without transport encryption. Use only on a trusted LAN and preferably a dedicated read-only RouterOS account. Credentials are not persisted and the password field is cleared before connecting.\n- No router settings are changed. Traffic limits, blocking, quotas, scheduling and guest Wi-Fi remain unavailable until their controls are separately implemented and verified.\n\n## Version 1.0.8 — opt-in background device monitoring
- Adds bounded local IPv4 subnet discovery using reachability probes and the Android ARP neighbour cache where accessible.
- Displays discovered IP and MAC addresses and flags devices first observed after the initial baseline.
- Sends Android notifications for newly observed devices when notification permission is granted.
- Adds an opt-in WorkManager monitor that checks the active Wi-Fi network approximately every 15 minutes. Android may delay periodic work due to battery and system policies.
- The first scan creates a baseline; it does not classify every already-connected device as new.
- Scans no more than 512 hosts per pass on unusually large subnets.

## Earlier foundation
- Version 1.0.6 added vendor-neutral router/client/traffic/quota/schedule/guest-Wi-Fi models and a capability-based RouterAdapter contract.
- Removed the hard-coded D-Link management address; router discovery uses the active IPv4 default gateway.

## Planned integration phases
1. Improve device inventory using authenticated router client tables.
2. MikroTik RouterOS adapter for clients, traffic counters, access rules, queues, quotas and schedules where supported.
3. OpenWrt adapter using authenticated management interfaces.
4. Model-specific adapters for other vendors, with a visible capability matrix.
5. Guest Wi-Fi management with separate SSID/password, expiry, QR sharing and guest isolation only on routers that expose those controls.

## Important limitations
- Local subnet probing can miss devices that block ICMP/TCP probes; Android may restrict ARP neighbour-cache access. Authenticated router client lists are more reliable.
- Background monitoring is opt-in and periodic, not instantaneous; Android can defer it. A router API adapter will provide more reliable new-client events.
- Per-device monthly usage requires reliable router counters or continuous collection; it cannot be guaranteed on every router.
- Guest Wi-Fi requires router support for a guest SSID or equivalent isolated network.
- MAC randomization can make a phone appear as a different device on different networks.
- Remote management requires an explicitly configured secure route such as a vendor cloud API or VPN.

The app does not guess passwords, bypass authentication, or claim unsupported controls are available. Router credentials must be supplied by the owner and stored only with Android Keystore-backed protection when persistent storage is implemented.

## Build
GitHub Actions builds a debug APK on pushes to `main`.

Package: `com.aboadam.router`


## Version 1.0.17 — device monitoring reliability
- Prevent empty or interrupted scans from establishing the first-seen device baseline.
- Only valid, non-zero MAC addresses are stored as device identities for new-device alerts.
- The first valid scan seeds the baseline without sending misleading new-device notifications.


## Version 1.0.18 — reliable in-app updates
- Download update APKs into private internal app storage, not the public Downloads folder.
- Reject HTML/error responses, incomplete files, invalid APK archives, wrong package IDs, and mismatched version codes before installation.
- Open Android's per-app unknown-source permission screen when needed, then launch the system package installer with a FileProvider URI.
