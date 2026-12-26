# AboAdam Router 1.0.22

## Implemented
1. Added an on-demand gateway reachability check using short TCP connection attempts.
2. Added DNS resolution verification using a public hostname.
3. Added HTTPS connectivity verification with an HTTP status result.
4. Displays independent outcomes and elapsed time for each check.
5. Keeps network probes off the Compose main thread.
6. Handles unavailable gateway / blocked probe ports without treating them as proof that the router is offline.
7. Explains that connectivity diagnostics do not imply router configuration support.
8. Does not collect, display, or transmit router credentials.
9. Keeps the check user-initiated rather than running continuous network traffic.
10. Adds a dedicated diagnostics card to Settings.
