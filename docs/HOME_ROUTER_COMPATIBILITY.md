# Home Router Compatibility Catalogue

Last reviewed: 2026-12-26

This is a growing inventory for AboAdam Router, not a claim that every listed device is already supported by the app. Egypt is priority 1, followed by the UAE. Models are separated by ISP and retail channel, and evidence is labelled so that confirmed offerings are not confused with community reports or generic candidates.

## Egypt — priority 1

### WE / Telecom Egypt

| Exact model / family | Connection | Evidence and status |
|---|---|---|
| ZTE ZXHN H188A | ADSL/VDSL2, dual-band | Official WE Premium Router listing; model confirmed. |
| Huawei DN8245V | VDSL gateway | Reported as a WE Super Vectoring model; secondary source, verify current availability and hardware revision. |
| ZTE ZXHN H168N | ADSL/VDSL family | Listed in WE router material and secondary local references; verify exact suffix/revision. |
| TP-Link VN020-F3 | VDSL | Reported in local WE router catalogue references; exact ISP firmware/revision must be captured. |
| Huawei DG8045 / HG630 V2 | VDSL/ADSL legacy family | Older WE-market leads only; confirm operator firmware and revision from device label. |

Official / supporting sources:
- https://te.eg/en/web/guest/w/premium-router
- https://www.tazkranet.com/super-vector/
- https://onetecheg.com/43445/

### Orange Egypt

| Exact model / family | Connection | Evidence and status |
|---|---|---|
| ZTE ZXHN H188A | ADSL/VDSL2, dual-band | Official Orange Egypt home DSL page names this model. |
| Orange Home DSL Standard VDSL Router | VDSL, 2.4 GHz | Official offer confirms a standard single-band device, but does not publish its exact manufacturer/model. Do not guess its model. |

Sources:
- https://dsl.orange.eg/en/packages/Home-internet-packages
- https://dsl.orange.eg/ar/packages/home-internet-packages

### Vodafone Egypt

| Exact model / family | Connection | Evidence and status |
|---|---|---|
| ZTE ZXHN H188A V2 | VDSL2, dual-band | Official Vodafone Egypt product page identifies this exact model. |
| Huawei DG8045 | VDSL2, single-band offer | Official Vodafone Egypt product page identifies this model. |

Sources:
- https://web.vodafone.com.eg/en/dualband-router
- https://web.vodafone.com.eg/en/single-band-router

### e& Egypt (Etisalat Misr)

| Exact model / family | Connection | Evidence and status |
|---|---|---|
| D-Link DSL-224 | ADSL/VDSL2 | Listed for sale in the official e& Egypt e-shop. |
| ZTE G5TS | 5G fixed wireless | Listed in the official e& Egypt e-shop. |
| Huawei H153-381 | 5G fixed wireless | Listed in the official e& Egypt e-shop. |
| Other DSL/FTTH gateways | DSL / fibre | Inventory not yet published by exact model; collect from official offers and device labels before adding model claims. |

Sources:
- https://www.etisalat.com.eg/eshop2/product/D-Link-VDSL-Router--DSL-224?pid=5264
- https://www.etisalat.com.eg/eshop2/product/zte-5g-router-g5ts?pid=174132
- https://www.etisalat.com.eg/eshop2/product/Huawei-5G-Router-H153-381?pid=128907

## UAE — priority 2

### du

| Exact model / family | Connection / type | Evidence and status |
|---|---|---|
| Linksys E5400 | Dual-band router | Listed by du as a home package router. |
| Linksys WRT3200 | Dual-band router | Listed by du as a home package router. |
| Linksys Velop dual-band | Mesh Wi-Fi | Listed by du; exact node model may vary. |
| Linksys Velop tri-band | Mesh Wi-Fi | Listed by du; exact node model may vary. |
| Linksys MX / SPN family | Mesh Wi-Fi 6 candidate | Community-reported customer hardware only; not an official du-wide model guarantee. Verify label before adding a device-specific adapter. |

Sources:
- https://www.du.ae/personal/support/articledetail?artid=PROD-50749&lang=en-US
- https://www.du.ae/about/media-centre/newsdetail/dus-latest-home-service-plans-brings-linksys-award-winning-velop
- https://www.reddit.com/r/dubai/comments/1iw5alz

### e& UAE

| Exact model / family | Connection / type | Evidence and status |
|---|---|---|
| e& managed Wi-Fi 7 router | Fibre home gateway / Wi-Fi 7 | Official e& UAE plan pages confirm the managed Wi-Fi 7 router, but do not publish a manufacturer/model number in the cited offer. Keep as an unidentified device family until its label is known. |
| e& Home Wireless 5G CPE | 5G fixed wireless | Official home wireless offer confirms an optional 5G plug-and-play router; exact make/model varies or is not disclosed on the cited page. |
| Full Home Wi-Fi mesh equipment | Managed mesh | Service confirmed; exact hardware model not disclosed in the cited public page. |

Sources:
- https://www.eand.ae/en/index.html
- https://www.eand.ae/en/c/home/full-home-wifi.html
- https://www.eand.ae/en/c/home/plans/details/elife-neo/neo-2g.html

## Retail and bring-your-own-router compatibility track

These are additional retail models/families to investigate, not claims of ISP supply or current app support.

| Brand | Model / family leads | Notes |
|---|---|---|
| D-Link | DIR-853 (owner label: H/W A4, F/W 2.00(ET)); DIR-825M; DIR-X1860; R15; COVR; DWR cellular family; DSL-224 | **The owner supplied the exact DIR-853 label: H/W Ver. A4 and F/W 2.00(ET).** A previous conversation called it “DIR-853 V4”; the physical label now takes precedence for implementation. Do not append “B”, and do not assume that V4 and H/W A4 are interchangeable revision names without vendor documentation. |
| TP-Link | Archer VR300, VR400, VR600, VX1800v; TD-W9950, TD-W9960, TD-W8961N; Archer AX / Deco families | Separate DSL gateways, Ethernet routers, and mesh devices; firmware region matters. |
| Huawei | DG8045, DN8245V, HG630 V2, EchoLife / Home Gateway families, H153-381 | Do not treat family names as exact models; confirm suffix and firmware. |
| ZTE | ZXHN H168N, ZXHN H188A, ZXHN H188A V2, G5TS, ZXHN F-series ONT/gateway families | Hardware and ISP firmware variants need separate tests. |
| Linksys | E5400, WRT3200, Velop, MX family | UAE du is a confirmed channel for some listed models; retail/ISP variants may differ. |
| Nokia / FiberHome / Sercomm / Zyxel | ISP fibre ONT/router families | Candidate manufacturers only; add exact models when a local ISP/device source confirms them. |
| Tenda / TOTOLINK | Home routers and mesh families | Retail compatibility track; exact models to be added from regional catalogues and tested units. |

D-Link DIR-853 note: D-Link's DIR-853 product line has multiple hardware/firmware families in different regions. Never assume that firmware for one revision applies to another. The owner's current physical label identifies **DIR-853, H/W A4, F/W 2.00(ET)**. This is the implementation record. Keep the earlier “V4” wording as an unverified historical alias only until D-Link documentation confirms its relationship to A4. Treat legacy/security status separately from compatibility.

## Inventory expansion rules

- Keep separate lists for ISP-supplied DSL/VDSL, FTTH ONT/gateway, 4G/5G CPE, retail Ethernet routers, and mesh systems.
- Do not claim that a provider supplies a model unless an official provider source or a clearly labelled supporting source identifies it.
- Record older/discontinued models as legacy, not as current offers.
- When an offer page omits the exact model, record it as “model not disclosed”; never fill the gap with a guessed model.
- Expand the catalogue by country, provider, exact model, hardware revision, firmware build, WAN type, and evidence source. The current list is not exhaustive.

## Required record for every model and firmware

1. Country and ISP / retail channel.
2. Exact brand and model printed on the device; hardware revision and firmware build recorded separately.
3. WAN type: ADSL, VDSL, FTTH/GPON, cable, 4G, or 5G.
4. Admin URL, login page type, username requirement, password-only behavior, and first-time setup requirements.
5. Authenticated client-list method and reliability.
6. Individually verified capabilities: SSID/password, band/channel, DHCP reservations, client block/allow, per-device speed limit, schedules, usage counters, guest Wi-Fi/isolation, reboot, backup/restore.
7. Test evidence and result per firmware. Never inherit support from another hardware or firmware revision.

## Implementation gates

- **Detected:** gateway or vendor fingerprint seen; no control implied.
- **Identified:** exact model and hardware revision confirmed.
- **Login tested:** authentication flow verified on that model/firmware.
- **Read-only supported:** router-provided client/status data verified.
- **Control supported:** each individual write action tested and documented.
- **Regression checked:** previously supported firmware variants still pass.

No password guessing, authentication bypass, or invented client/device records. If the exact model is not supported, the app opens its genuine admin page and keeps unsupported feature controls unavailable.

## Newly verified device inventory — 26 Dec 2026

The following exact retail/provider listings were checked against provider product pages. These additions expand the catalogue beyond fixed-line DSL routers. A product-store listing means the item is sold through that provider's shop; it does not automatically mean it is the router supplied with every broadband plan.

### WE / Telecom Egypt — additional devices

| Exact model | Type | Evidence / classification |
|---|---|---|
| ZTE K10 Home 4G | LTE Cat 4 home router | Official WE product page; model and 4G category explicitly named. |
| Nokia AC1200 Wi-Fi Mesh Beacon | Mesh node | Official WE home-device catalogue; accessory/mesh, not the DSL modem. |
| TP-Link AC1750 Dual Band Mesh Wi-Fi Range Extender | Wi-Fi extender | Official WE home-device catalogue; extender, not a router. |
| TP-Link AC750 Wi-Fi Range Extender | Wi-Fi extender | Official WE home-device catalogue; extender, not a router. |

Sources:
- https://www.te.eg/en/web/guest/w/4g-cat4-router-k10-home
- https://www.te.eg/en/personal/home/one-home/annually

### e& Egypt — additional retail and mobile-router devices

| Exact model | Type | Evidence / classification |
|---|---|---|
| D-Link DSL-245G | VDSL2 router | Official e& Egypt D-Link shop listing. |
| D-Link DWR-M961 CAT6 With B41 | 4G/LTE router | Official e& Egypt D-Link shop listing; verify exact regional hardware revision. |
| D-Link DWR-M920 With B41 | 4G/LTE router | Official e& Egypt D-Link shop listing; verify exact regional hardware revision. |
| ZTE MF937 CAT4 | Portable 4G hotspot | Official e& Egypt shop listing. |
| ZTE U10E CAT4 | Portable 4G hotspot | Official e& Egypt ZTE catalogue listing. |
| ZTE U20 CAT6 | Portable 4.5G hotspot | Official e& Egypt shop listing. |
| ZTE MF971R CAT6 | Portable 4.5G hotspot | Official e& Egypt shop listing. |
| ZTE MF920V1A | Portable 4G hotspot | Official e& Egypt shop listing. |
| ZTE MF79U 2 | USB 4G Wi-Fi modem | Official e& Egypt shop listing; USB modem/hotspot, not a full home gateway. |
| Sico S50 Cat6 | 4.5G router | Official e& Egypt shop brand catalogue listing. |
| ZTE H196A Dual Band | Mesh repeater | Official e& Egypt ZTE catalogue listing; repeater, not the primary router. |

Sources:
- https://www.etisalat.com.eg/eshop2/brand/D-Link?brandId=66&recommendation=false
- https://www.etisalat.com.eg/eshop2/brand/ZTE?brandId=65&recommendation=false
- https://www.etisalat.com.eg/eshop2/product/ZTE-4G-I-Modem-MF937-CAT4?pid=83270
- https://www.etisalat.com.eg/eshop2/product/ZTE-4.5G-I-Modem-U20-CAT6?pid=129057
- https://www.etisalat.com.eg/eshop2/product/ZTE-4.5G-I-Modem-MF971R-CAT6?pid=5015
- https://www.etisalat.com.eg/eshop2/product/ZTE-4G-I-Modem-MF920V1A?pid=5014
- https://www.etisalat.com.eg/eshop2/product/ZTE-4G-USB-Wifi-MF79U-2?pid=5164
- https://www.etisalat.com.eg/eshop2/brand/Sico?brandId=67&recommendation=false

### Vodafone Egypt — fibre/compound equipment

| Exact model / family | Type | Evidence / classification |
|---|---|---|
| Huawei HG8245W5-6T | FTTH ONT/router variant | Vodafone Egypt support page references this model in its fibre-router guidance; applies to the described compound/fibre context, not a nationwide universal supply claim. |
| Other Vodafone fibre gateways | FTTH ONT/router | Exact model not disclosed consistently; capture label and firmware before adding a model-specific adapter. |

Source:
- https://web.vodafone.com.eg/ar/hc-support

### du — model changes and ISP-specific variants

The official du support page lists E5400, WRT3200, Velop dual-band and Velop tri-band. Customer reports from 2025 mention Linksys WHW0103 and an ISP-specific SPNMX56 / MX5500-family Wi-Fi 6 unit. Keep those as **community-reported delivered hardware**, not as a guaranteed official model for every du subscriber; packages and stock can change.

Source:
- https://www.du.ae/personal/support/articledetail?artid=PROD-50749&lang=en-US
- https://www.reddit.com/r/dubai/comments/1iw5alz

### e& UAE — current generation

| Exact model / family | Type | Evidence / classification |
|---|---|---|
| Managed Wi-Fi 7 router — manufacturer/model undisclosed | Fibre router | e& UAE Fibre+ announcement says eligible plans receive a Wi-Fi 7 router, but the public announcement does not identify its make/model. Do not invent a model number. |
| Home Wireless 5G CPE — model varies/not published | 5G home router | Provider offer confirms 5G home wireless hardware, but the cited public page does not identify a universal exact model. |

Sources:
- https://www.eand.com/en/news/13-may-26-home-connectivity-with-fibre.html
- https://www.eand.ae/en/c/home/full-home-wifi.html

## Important scope separation

- **Primary routers/gateways:** manage the LAN, DHCP, Wi-Fi and WAN connection.
- **ONTs:** terminate fibre; some are combined ONT/router gateways, others are bridge-only. Identify the actual role before enabling controls.
- **Mesh nodes/repeaters/extenders:** extend Wi-Fi and may be managed by a controller/app; do not classify them as the main router.
- **Portable hotspots/USB modems:** have a smaller feature set and often a different admin API from home DSL routers.
- **ISP-specific firmware:** the same retail model can have a different login flow and API under an ISP build. Treat each firmware as a separate compatibility target.

## Current completeness status

This catalogue is broader, but still not a complete census of all router models ever distributed in Egypt or the UAE. Provider pages frequently omit exact model identifiers for standard routers, fibre ONTs, mesh nodes and 5G CPE. Those entries intentionally remain unidentified instead of being filled with guesses. The next useful additions require exact device labels, official archived offers, or verified customer-unit photographs plus model/firmware information.


## User-confirmed physical devices — 26 Dec 2026

These entries come from labels supplied by the owner. They confirm the exact hardware observed on those units, but do **not** mean that router login, status reading, or configuration controls have been implemented or tested in AboAdam Router. Serial numbers, MAC addresses, Wi-Fi passwords, and administrator passwords are intentionally excluded from this public catalogue.

### TP-Link TL-WA850RE

| Field | Label information / classification |
|---|---|
| Model | TP-Link TL-WA850RE |
| Device type | 300 Mbps Wi-Fi Range Extender (repeater), **not a primary router** |
| Default access hostname | `tplinkrepeater.net` |
| Factory SSID shown on label | `TP-Link Extender` |
| Power | 100–240 V AC, 50/60 Hz, 0.1 A |
| Label suffix | UK/7.0 |
| Compatibility status | Identified from owner-provided label; extender-specific discovery/management still untested. |

### ZTE ZXHN H168N

| Field | Label information / classification |
|---|---|
| Model | ZTE ZXHN H168N |
| Device type | VDSL CPE / DSL gateway |
| Label date | July 2021 |
| Power | 12 V DC, 1 A |
| Compatibility status | Exact model confirmed from owner-provided label; hardware revision, firmware build, admin URL and authenticated management methods remain to be collected. |

### D-Link DIR-853 — owner’s physical unit

| Field | Label information / classification |
|---|---|
| Printed model | D-Link DIR-853 |
| Hardware revision | A4 |
| Firmware build | 2.00(ET) |
| Regional firmware marker | ET, as printed on the label |
| Default router IP | `192.168.0.1` |
| Default username | Label says Admin; do not assume this remains unchanged |
| Device type | Dual-band home Wi-Fi router |
| Compatibility status | Physical unit identified as DIR-853 / H/W A4 / F/W 2.00(ET). Firmware-specific login and control support are not yet tested. |

**Revision naming correction:** the earlier catalogue's generic target entry “DIR-853 V4” was based on the owner's earlier wording. The physical label now supplied identifies this actual unit as **DIR-853, H/W Ver. A4, F/W Ver. 2.00(ET)**. Keep both statements in the device history without treating “V4” as equivalent to hardware revision A4. The A4 / 2.00(ET) combination must have its own compatibility record; do not reuse another DIR-853 revision's firmware/API assumptions.

### Security and data-handling note

Credentials and unique device identifiers were present in the submitted label text. They are deliberately not copied into this repository, app source, issue reports, or public documentation. Since working Wi-Fi and administrator credentials were pasted into a chat, change both the router administrator password and Wi-Fi password from the router's trusted local admin interface. Never store default or user passwords in the compatibility catalogue.


## Owner-confirmed physical devices — 26 Dec 2026

These entries were transcribed from labels supplied by the owner. Serial numbers, MAC addresses, Wi-Fi passwords, router passwords, and mydlink identifiers are intentionally excluded from this public repository.

| Exact printed model | Device class | Owner-confirmed hardware / firmware | Management address | Implementation state |
|---|---|---|---|---|
| TP-Link TL-WA850RE | 300Mbps Wi-Fi range extender | Label identifies model TL-WA850RE; hardware/firmware revision not fully confirmed from the provided label | http://tplinkrepeater.net | Inventory only; do not classify as the main gateway router |
| ZTE ZXHN H168N | VDSL CPE / Wi-Fi router | Label identifies ZXHN H168N; dated July 2021 | Not recorded | Inventory only; exact firmware and login flow remain to be tested |
| D-Link DIR-853 | Dual-band home router | H/W Ver. A4; F/W Ver. 2.00(ET) | 192.168.0.1 (label supplied by owner; runtime gateway discovery remains dynamic) | Exact owner label recorded; authenticated client API and write controls untested |

### Model naming and privacy rules

- For the D-Link unit, use the printed model **DIR-853** and store **H/W A4** and **F/W 2.00(ET)** in separate fields. Do not silently convert the hardware revision into a “V4” model suffix.
- The earlier name “DIR-853 V4” is retained only as an unverified historical alias until official D-Link documentation confirms equivalence.
- The TP-Link TL-WA850RE is a range extender, not a primary router. Its repeater management host is not a guarantee that the app can configure every setting.
- Never commit owner MAC addresses, serial numbers, SSIDs, Wi-Fi passwords, router admin passwords, mydlink IDs, or other account/device secrets to source control.
- A label-confirmed inventory entry is not equivalent to a tested integration. Login, read-only data, and every write capability must pass separate tests on the exact firmware.

## Feature research and implementation backlog

The following feature groups were compared with TP-Link Tether, LuCI Mobile, and YALA. These are product ideas and compatibility-gated backlog items, not claims that they already work on every AboAdam-supported router.

1. Unified network dashboard with connection state, uptime, and traffic history.
2. Router and range-extender classification kept distinct.
3. Searchable connected-device list by name, IP, or MAC.
4. Device identity labels and vendor hints with confidence levels.
5. Per-device traffic history where the router exposes counters.
6. Device access pause/block only through a verified router API.
7. Scheduled access rules and parental profiles only where supported.
8. Guest Wi-Fi setup with isolation only where the router supports it.
9. Wi-Fi QR sharing without exposing passwords in diagnostics or logs.
10. Wireless channel congestion scan where supported by the router.
11. Router-side internet diagnostics: ping, DNS, and route checks when an API exists.
12. Connection quality and speed-test reporting with clear measurement source.
13. Security review for HTTP admin pages, exposed management ports, and weak configuration warnings.
14. Configuration backup/export with secrets redacted by default.
15. Firmware update availability checks using exact model, hardware revision, region, and firmware family.
16. DHCP reservations and device naming where the router API supports them.
17. Network activity timeline and owner notifications for newly verified clients.
18. Multi-router profiles with isolated credentials and per-device capability maps.
19. Local encrypted credential storage and optional biometric re-authentication before sensitive changes.
20. Self-device lockout protection and rollback checks before applying firewall or access-control changes.

### Single-entry navigation rule

Every feature must have one canonical destination. Dashboard summaries may show status, but must not create duplicate shortcuts that open the same screen. Security, diagnostics, reports, and general settings must remain distinct destinations only when each provides a genuinely different task. Remove duplicate controls rather than renaming them.
