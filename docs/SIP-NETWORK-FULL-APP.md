# SIP Network — full application build

## Product outcome

SIP Network is the mobile-first operator app for the SIP-01 ecosystem. It brings the Android relay, Crawlstr, Indexstr, peer replication and network discovery into one coherent product. The Android app is the persistent node runtime; the PWA is the browser-based companion and lightweight node.

## Implemented in the current Android branch

- SIP Network launcher identity and product header.
- Native dashboard backed by the existing relay lifecycle and database.
- Live local SIP-01 metrics from Room: indexed observations, distinct URLs and contributing indexer pubkeys.
- Five-tab navigation: Node, Crawlstr, Indexstr, Search and Settings, with native Local SIP-01 Index and Relay Discovery drill-down screens.
- First-party Crawlstr v3, Indexstr v3 and 0xSearchstr sites opened inside an Android WebView with JavaScript, DOM storage, IndexedDB support, file selection and in-app back/forward/reload controls.
- Main-frame navigation is restricted to the configured first-party origin; external links are handed to Android.
- Existing native SIP-01 replication settings and sync status remain in place.
- Native local index document browser with Room-backed search over stored observations.
- Native NIP-11 relay inspector with endpoint validation, bounded response size, timeout and NIP-50/SIP-01 capability detection.
- API-specific adaptive launcher icons for Android 8+ and themed monochrome icon for Android 13+.
- Debug APK built and uploaded by the Android CI workflow.

The web modules are the actual hosted browser applications, not copied mock screens. Their device-local browser queues and indexer identities remain owned by those apps. Android browser execution is not advertised as an always-on background crawler.

## Existing foundation (preserve, do not rewrite)

The current Android application is a Citrine-derived native Nostr relay with SIP-01 kind 39697 ingestion validation, URL/content identity test vectors, structured web-document indexing, NIP-50 search, NIP-11 capability advertisement, peer replication, Room storage, foreground WebSocket service, database import/export and optional Tor support.

Keep the existing package ID, database schema and relay protocol stable during the first migration. Preserve Citrine MIT attribution and upstream notices. No destructive database migration or key handling change without dedicated migration tests.

## Product modules

1. **Node overview** — real relay lifecycle, runtime health, storage, active connections, current network exposure and diagnostics. Unknown metrics remain explicitly unknown; never fabricate live counts.
2. **Relay** — Nostr WebSocket service, relay metadata, access control, local/Wi-Fi/Tor addresses, connection list, event retention and backup.
3. **Crawlstr** — seed management, crawl jobs, scope/robots/rate limits, scheduling, resource controls, observation preview and signed kind 39697 publishing. Reuse Crawlstr engine behaviour rather than fork its rules.
4. **Indexstr** — document inventory, filters, tags/categories, file ingestion, deduplication and NIP-50 query interface. Reuse Indexstr semantics and SIP-01 canonical test vectors.
5. **Replication** — peer selection, sync status, Wi-Fi/metered controls, queue visibility, retry and conflict/deduplication reporting. NIP-77 where supported, safe fallback otherwise.
6. **Network discovery** — relay discovery, NIP-11 inspection, NIP-66 monitor evidence, active WebSocket checks and NIP-50 capability probes. Display probe time and evidence; do not treat one monitor as authoritative.
7. **Identity & security** — Nostr signer integration, key isolation, permissions, private-event handling, export/restore and explicit exposure controls.
8. **Search & AI** — federated SIP-01 search and optional DVM/AI tool discovery. Never expose private keys or private events to tools by default.

## Runtime model

- **Android APK:** native Kotlin/Compose shell and native foreground relay service. Android lifecycle, notification, battery and network constraints are surfaced honestly.
- **PWA:** shared web product shell, IndexedDB/offline queue and browser-compatible Crawlstr/Indexstr workflows. Browser background execution is best-effort; it is not marketed as an always-on relay.
- **Headless node:** existing Scrapling/Python workers on VPS/Umbrel remain the continuous crawl/index execution tier. Mobile app can configure and observe them through authenticated APIs when those APIs are implemented.

## Delivery sequence

### Phase 1 — app foundation
- [x] SIP Network product identity and navigation shell.
- [x] Preserve the existing relay lifecycle and database.
- [x] Add Crawlstr, Indexstr and 0xSearchstr browser module entry points.
- [x] Add reactive local SIP-01 index metrics.
- [x] Browse/search locally stored SIP-01 documents.
- [x] Inspect user-supplied relays through NIP-11 and detect advertised NIP-50/SIP-01.
- [x] Android unit tests, ktlint, Android Lint and debug APK build verified in CI.

### Phase 2 — native relay operator experience
- Node overview, connection diagnostics, relay settings and safe exposure modes.
- Storage/backup/restore and replication queue visibility.
- Accessibility, responsive layouts and German/English strings.

### Phase 3 — Crawlstr and Indexstr
- [x] Integrate the live browser applications through the Android WebView runtime.
- [x] Preserve the web apps' device-local queues, indexer identity and file-import flows.
- [ ] Add authenticated management/observation APIs for remote Scrapling nodes.
- [ ] Add native crawl/index job monitoring and a shared cross-module outbox.
- [ ] Add Android/PWA end-to-end conformance tests for signed SIP-01 publication.

### Phase 4 — network federation
- Relay discovery, NIP-11/NIP-66 evidence, NIP-77 sync and capability directory.
- Peer trust/evidence presentation and network health diagnostics.

### Phase 5 — PWA and release
- [x] Installable PWA with offline shell caching and honest browser runtime limits.
- [x] PWA syntax, manifest, icon, DOM-binding and route validation in CI.
- [x] Android lint, unit tests and debug APK build/upload in CI.
- [ ] Shared API contracts with Android and headless nodes.
- [ ] Production release signing pipeline, privacy/security review and operator documentation.

## Acceptance gates

- SIP-01 canonical normalization/hash/validation vectors pass on every implementation.
- Existing Nostr relay tests and database migrations pass.
- Start/stop and restart survive app lifecycle transitions without orphan services.
- Private events are not replicated to public peers unless the operator explicitly configures it.
- Relay exposure is reported as local, LAN, Tor or public only when verified.
- Crawl jobs respect configured scope, robots policy and rate limits.
- PWA offline state and queue are observable; no promise of persistent browser background work.
- Debug APK is reproducibly built and uploaded by CI; production release signing keys remain outside the repository.
