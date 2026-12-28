# AboAdam Router — Version 1.0.23

AboAdam Router is focused on **consumer/home broadband routers** used in Egypt first, then the UAE. MikroTik and RouterOS are out of scope and are not included in the app.

## Version 1.0.23 — improved device discovery visibility
- Uses successful TCP probe results instead of discarding them after the scan.
- Shows responsive IPs even when Android does not expose their ARP/MAC entry.
- Clearly labels TCP-only observations as identity-unverified; they do not trigger new-device alerts or enter the known-device baseline.
- Keeps MAC-verified observations distinct from service responders to avoid claiming every responding IP is a confirmed physical device.

## Version 1.0.22 — network health diagnostics
- Adds an on-demand network health check for gateway TCP response, DNS resolution, and HTTPS internet connectivity.
- Shows each check independently with measured duration; failed checks remain distinct instead of reporting a misleading single “connected” status.
- Runs checks off the UI thread and does not collect router credentials or send device inventory.

## Version 1.0.21 — cleaner navigation and owner inventory
- Replaces duplicate dashboard shortcuts with a simpler home summary and one destination per bottom-navigation section.
- Adds an inline device list with search by hostname, IP, and MAC, plus expand/collapse of results.
- Adds an owner-confirmed router inventory inside the router screen, distinguishing the TP-Link TL-WA850RE range extender from gateway routers.
- Records ZTE ZXHN H168N and D-Link DIR-853 H/W A4 / F/W 2.00(ET) without storing private label secrets.
- Combines report refresh and copy into one action and clarifies that security checks do not imply router-side blocking support.

## Version 1.0.20 — consumer-router focus
- Removes the MikroTik screen, RouterOS API code, and related source files.
- Keeps generic gateway discovery, local device discovery, router-page detection, diagnostics, and in-app update support.
- Does not claim that a router is fully manageable merely because its brand or login page was detected.

## Priority markets

### Egypt — first priority
Build the model and firmware catalogue around the four home fixed-internet providers:
1. WE / Telecom Egypt
2. Orange Egypt
3. Vodafone Egypt
4. e& Egypt (formerly Etisalat Misr)

For each provider, collect the router make, exact model/hardware revision, firmware version, connection type (VDSL/FTTH/4G/5G), admin login style, and the controls actually exposed by that firmware. Include old installed-base devices as well as currently supplied devices.

### UAE — second priority
- ISP-supplied home gateways from e& UAE and du.
- Retail/home routers commonly used with those connections, especially D-Link and TP-Link.
- Include DSL, fibre/ONT-connected routers, mesh, and fixed-wireless 4G/5G CPE where relevant.

## Integration policy
- Discovery is vendor-neutral and uses the active default gateway; no fixed router IP is assumed.
- A brand/model guess from a web page is only a hint. Exact model support requires a reliable fingerprint or owner-confirmed model/revision.
- Build integrations by model + hardware revision + firmware family, not by brand name alone.
- Router controls are capability-based. Blocking, schedules, speed limits, quotas, guest Wi-Fi, Wi-Fi changes, reboot, and client tables appear only when that exact integration exposes and verifies them.
- Do not guess credentials, bypass login, or store router passwords without an explicit secure design.
- If a model is not integrated, show the detected admin page and provide safe diagnostics rather than pretending to control it.

## Current functionality and limitations
- Active gateway and local IPv4 details.
- Basic router web-page and common management-port probing.
- Local network device discovery using reachable hosts and valid MAC observations where Android exposes them.
- Optional periodic device monitoring and new-device notifications (subject to Android background and notification permissions).
- Diagnostic report generation and in-app update validation.

Authenticated router client tables are more reliable than phone-side subnet probing. Android may restrict neighbour/ARP information, and some devices block probes. Per-device usage, blocking, speed controls, guest networks, and remote management are not universal features.

## Build
GitHub Actions builds the Android app on pushes to `main`.

Package: `com.aboadam.router`


## Release 1.0.24 — automatic discovery and in-app router login

- Start a gateway/device discovery pass automatically when the home screen opens.
- Add an in-app WebView for the router's own local administration page.
- Authentication remains on the router's original login page; the app does not collect, log, or persist the admin password.
- Restrict the embedded admin browser to the detected gateway host and local addresses.
- Block external navigation, file/content access, third-party cookies, mixed content, and SSL certificate bypass.
- Keep the external-browser option available as a fallback.
- Per-device speed limits, quotas, blocking, schedules, traffic counters, and guest Wi-Fi remain unavailable until an exact model/firmware adapter is verified.
