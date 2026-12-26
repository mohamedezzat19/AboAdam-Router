# Home Router Compatibility Catalogue

Last reviewed: 2026-12-26

This is the working inventory for AboAdam Router. **Egypt is the first priority.** The catalogue deliberately separates confirmed market evidence from verified app support: listing a router here does not mean its login or management API has already been implemented.

## Egypt — priority 1

Fixed home broadband providers to cover:

| Provider | Catalogue scope | Status |
|---|---|---|
| WE / Telecom Egypt | Current and legacy VDSL/ADSL gateways; FTTH/ONT-connected routers where supplied | Provider confirmed; exact device inventory to collect |
| Orange Egypt | Current and legacy DSL/fibre home gateways | Provider confirmed; exact device inventory to collect |
| Vodafone Egypt | Current and legacy DSL/fibre home gateways | Provider confirmed; exact device inventory to collect |
| e& Egypt (Etisalat Misr) | Current and legacy home broadband gateways | Provider confirmed; exact device inventory to collect |

The four operators are named together in reporting on NTRA-approved fixed-internet plans. The NTRA licensee list also identifies Telecom Egypt/WE, Vodafone, and Orange internet/data operations. Sources:
- https://english.ahram.org.eg/NewsContentP/3/567428/Business/NTRA-approves-new-internet,-mobile-prices-to-expan.aspx
- https://tra.gov.eg/wp-content/uploads/2023/10/Telecommunication-Services-Licensees.pdf

## UAE — priority 2

| Provider / channel | Device families to catalogue | Status |
|---|---|---|
| e& UAE home fibre | ISP-managed fibre gateways, including current Wi-Fi 7 generation | Current Wi-Fi 7 router offering confirmed; exact model varies / not identified in public plan page |
| e& UAE home wireless | 4G/5G fixed-wireless CPE | Product category confirmed; record exact supplied model per customer/device label |
| du home | ISP-provided Linksys E5400, WRT3200, Velop dual-band and Velop tri-band families | Models listed by du support; firmware/hardware revisions still need collection |

Sources:
- https://www.eand.com/en/news/13-may-26-home-connectivity-with-fibre.html
- https://www.eand.ae/en/c/home/plans/details/elife-neo/neo-2g.html
- https://www.du.ae/personal/support/articledetail?artid=PROD-50749&lang=en-US

## Retail brands and known model leads

| Brand | Model / family lead | Market / evidence | App support state |
|---|---|---|---|
| D-Link | DIR-853 V4B | User-confirmed target model; password-only login screen must be handled without forcing a username | Needs real-device + firmware testing |
| D-Link | DIR-825M, DIR-X1860, R15, COVR family, DWR cellular family | D-Link MEA catalogue and UAE retail listings | Catalogue leads only |
| TP-Link | Archer VR300, VR400, VR600, VX1800v; TD-W9950, TD-W9960, TD-W8961N | TP-Link UAE gateway catalogue | Catalogue leads only |
| Huawei | Home Gateway / HG and EchoLife families | Common ISP-gateway family to inventory from Egyptian/UAE device labels | Exact models/revisions pending |
| ZTE | ZXHN home gateway families | Common ISP-gateway family to inventory from device labels | Exact models/revisions pending |
| Nokia / FiberHome / Sercomm / Zyxel | ISP-supplied ONT/router families | Candidate manufacturers; add only against a documented local device/model | Pending evidence |
| Tenda / TOTOLINK | Retail home routers | General retail compatibility track | Catalogue leads only |

Sources:
- https://www.tp-link.com/ae/home-networking/all-gateways/
- https://dlink-mea.com/downloads/D-Link-Consumer-Product-Catalog-2026.pdf
- https://www.jumbo.ae/ar/brands/dlink

## Required record for every model and firmware

Each supported entry must capture:

1. Country and ISP / retail channel.
2. Brand, exact model, hardware revision (for example V1/V2/V4B), and firmware version/build.
3. WAN type: ADSL, VDSL, FTTH/GPON, cable, 4G, or 5G.
4. Admin URL, login page type, username requirement, password-only behavior, and whether first-time setup is required.
5. Authenticated client-list method and reliability.
6. Supported capabilities individually: SSID/password, band/channel, DHCP reservations, client block/allow, per-device speed limit, schedules, usage counters, guest Wi-Fi/isolation, reboot, backup/restore.
7. Test evidence and result per firmware; never inherit a feature from another revision without verification.

## Implementation gates

- **Detected:** the gateway or vendor fingerprint is seen; no control is implied.
- **Identified:** exact model and hardware revision are confirmed.
- **Login tested:** authentication flow is verified on that model/firmware.
- **Read-only supported:** router-provided client/status data is verified.
- **Control supported:** each individual write action is tested and documented.
- **Regression checked:** previously supported firmware variants still pass.

No password guessing, authentication bypass, or invented client/device records. If the exact model is not supported, the app opens its genuine admin page and keeps the feature controls unavailable.
