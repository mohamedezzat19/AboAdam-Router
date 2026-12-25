# AboAdam Router

Android router discovery and management foundation.

## Current first milestone
- Kotlin + Jetpack Compose Android app.
- Reads the active Wi-Fi DHCP gateway, phone IP and subnet mask.
- Checks common router administration ports on the detected gateway.
- GitHub Actions builds a debug APK on every push to `main`.

## Important
Finding a gateway or an open port does not prove that router administration is available. Full management is vendor/model-specific and requires the owner's authorized administrator credentials. The app does not bypass authentication.

## Build
```bash
gradle assembleDebug
```

Package: `com.aboadam.router`  
Version: `1.0.1 (1)`
