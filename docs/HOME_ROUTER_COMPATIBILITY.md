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
| D-Link | DIR-853 V4; DIR-825M; DIR-X1860; R15; COVR; DWR cellular family; DSL-224 | **DIR-853 V4 is the user-confirmed target name. Do not append “B”.** Its exact hardware revision and firmware build must be read from the device label/admin page before implementing a matching adapter. |
| TP-Link | Archer VR300, VR400, VR600, VX1800v; TD-W9950, TD-W9960, TD-W8961N; Archer AX / Deco families | Separate DSL gateways, Ethernet routers, and mesh devices; firmware region matters. |
| Huawei | DG8045, DN8245V, HG630 V2, EchoLife / Home Gateway families, H153-381 | Do not treat family names as exact models; confirm suffix and firmware. |
| ZTE | ZXHN H168N, ZXHN H188A, ZXHN H188A V2, G5TS, ZXHN F-series ONT/gateway families | Hardware and ISP firmware variants need separate tests. |
| Linksys | E5400, WRT3200, Velop, MX family | UAE du is a confirmed channel for some listed models; retail/ISP variants may differ. |
| Nokia / FiberHome / Sercomm / Zyxel | ISP fibre ONT/router families | Candidate manufacturers only; add exact models when a local ISP/device source confirms them. |
| Tenda / TOTOLINK | Home routers and mesh families | Retail compatibility track; exact models to be added from regional catalogues and tested units. |

D-Link DIR-853 note: D-Link's DIR-853 product line has multiple hardware/firmware families in different regions. Never assume that firmware for one revision applies to another. The catalogue entry stays exactly **DIR-853 V4** as supplied by the user; the physical label/admin information is required before selecting a firmware-specific implementation. Treat legacy/security status separately from compatibility.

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
