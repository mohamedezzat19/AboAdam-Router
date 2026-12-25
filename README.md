# AboAdam Router

Android router discovery and administration foundation.

## Version 1.0.4
- Adds a full-screen deep-blue night-sky background with softly glowing stars and translucent panels.

## Version 1.0.3
- Detects the active IPv4 default gateway using Android ConnectivityManager LinkProperties, with Wi-Fi DHCP fallback.
- Reads the phone IPv4 address and subnet mask.
- Checks common router web-management ports and probes available HTTP/HTTPS administration pages.
- Displays a cautious vendor fingerprint when recognizable branding appears in the page title or response.
- Shows the HTTP response code returned by the detected administration page.
- Offers to open the detected administration page in the user's browser.
- GitHub Actions builds a debug APK on pushes to main.

## Scope and safety
A vendor fingerprint is only a hint; it does not identify the exact model. The app does not guess passwords, bypass authentication, or claim that a router is manageable just because a port responds. Actual settings changes require the owner's administrator login and a verified model-specific adapter. Unsupported functions must remain clearly marked.

## Build
```bash
gradle assembleDebug
```

Package: `com.aboadam.router`
