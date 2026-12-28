# AboAdam Router 1.0.24

## Delivered in this batch

1. Automatic first network scan on app launch.
2. Gateway discovery uses the active network route.
3. The first scan retains verified responder and MAC-identity rules.
4. A dedicated in-app router administration screen.
5. Router login is rendered by the router's own web interface.
6. Credentials are not copied into app fields.
7. Credentials are not written to diagnostics.
8. Credentials are not stored by app preferences.
9. The embedded page is restricted to the detected gateway host.
10. Only HTTP and HTTPS schemes are accepted.
11. Non-local gateway targets are rejected.
12. External-site navigation is blocked in the embedded screen.
13. File URL access is disabled.
14. Content URL access is disabled.
15. Third-party cookies are disabled.
16. Mixed-content loading is blocked.
17. SSL certificate errors are cancelled rather than bypassed.
18. Multiple windows and JavaScript-created windows are disabled.
19. The browser session is cleaned up when the screen is destroyed.
20. The external browser remains available as a fallback.

## Compatibility truth

The embedded page provides genuine access to the router's own login and administration interface. It is not an authenticated vendor API adapter. Per-device bandwidth limits, monthly quotas, block/allow, schedules, traffic counters, guest Wi-Fi, and reboot remain unavailable until each operation is verified against the exact model and firmware. The first integration target remains D-Link DIR-853 H/W A4 / F/W 2.00(ET).
