# AboAdam Router 1.0.21 — implementation notes

## Delivered in this release

1. Removed the dashboard quick-action grid that repeated destinations already present in bottom navigation.
2. Kept one canonical navigation destination for Devices, Router, and Settings.
3. Removed the separate device-list popup entry point from the Devices screen.
4. Added inline device search by hostname.
5. Added inline device search by IPv4 address.
6. Added inline device search by MAC address.
7. Added an explicit device count with a conservative "verified MAC" explanation.
8. Added refresh from the device list itself.
9. Added expand/collapse behavior for long device lists.
10. Added a clear empty state when no scan results exist.
11. Added owner-confirmed model inventory cards to the Router screen.
12. Classified the TP-Link TL-WA850RE as a range extender, not a primary router.
13. Added ZTE ZXHN H168N as a VDSL CPE.
14. Recorded D-Link DIR-853 hardware revision A4 and firmware 2.00(ET) as separate values.
15. Kept the older DIR-853 V4 wording as an unverified alias instead of assuming it is equivalent to H/W A4.
16. Combined diagnostic report refresh/copy into one action.
17. Clarified that security status is not the same as device blocking or router firewall control.
18. Added an explicit per-device support state to inventory cards.
19. Kept hardware/firmware testing gates separate from owner label confirmation.
20. Added a feature research backlog based on TP-Link Tether, LuCI Mobile, and YALA.

## Not implemented universally

Parental controls, device blocking, speed limits, guest Wi-Fi isolation, traffic accounting, firmware flashing, and remote administration remain capability-gated. These features must be implemented and tested against each exact router firmware before being shown as available.

## Privacy

The public catalogue deliberately excludes the owner's MAC addresses, serial numbers, Wi-Fi credentials, router administrator credentials, and mydlink identifiers.
