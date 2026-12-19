# SIP Network — a mobile Nostr relay and SIP-01 node

A fork of [Citrine](https://github.com/greenart7c3/Citrine) that brings the native Nostr relay, SIP-01 index storage/replication, Crawlstr, Indexstr and federated search into one Android application. The original relay remains a native foreground service; the crawler and search modules use the first-party browser applications.

**One network. Independent nodes. Shared knowledge.** One shared decentralized index. Many independent indexers. Many independent search engines. No single owner — and now the network fits in your pocket.

# SIP Network modules

The Android app provides five main destinations:

- **Node** — operate the local Nostr relay, view local/Wi-Fi/Tor addresses and inspect actual local SIP-01 index counts. Open the **Local SIP-01 index** to search recent documents in the native Room database.
- **Crawlstr** — the live [Crawlstr v3 browser node](https://crawlstr.shakespeare.wtf), including local link lists, file import and signed kind 39697 publishing.
- **Indexstr** — the live [Indexstr v3 distributed indexing network](https://indexstr-v3.vercel.app), including its browser queue, deterministic sharding and indexing workflows.
- **0xSearchstr Search** — [0xSearchstr](https://0xSearchstr.shakespeare.wtf), federated search over SIP-01 and public web providers.
- **Relay discovery** — inspect any supplied WebSocket relay URL through NIP-11, with advertised NIP-50 and SIP-01 capability detection.
- **Settings** — relay access, retention, backup, Tor, peer replication and SIP-01 scope/relay configuration.

The Crawlstr and Indexstr tabs host the actual first-party v3 applications inside dedicated Android WebViews. Each WebView is created lazily on first visit and remains composed while the user switches SIP Network destinations; navigation therefore no longer disposes the React application or invokes its crawler/indexer stop-on-unmount cleanup. Each app continues to own its IndexedDB queue and per-device signing identity. Search opens 0xSearchstr directly. Android can still throttle browser work when SIP Network itself is backgrounded or its process is killed; this change does not claim an always-on native crawler. Use the existing headless Scrapling node for unattended continuous crawling/indexing. The native relay remains its own foreground service.

# SIP-01 support

Crawlers like [Crawlstr v3](https://github.com/SIP-01/Crawlstr-v3) and [Indexstr v3](https://github.com/SIP-01/indexstr-v3) publish signed **kind 39697 web index observations**; this relay validates, indexes, replicates, and serves them — the same relay profile as the [UNCAGED Index Relay](https://github.com/NostrDanish/UNCAGED-Index-Relay), on Android:

- [x] **Ingestion validation (SIP-01 §12.4)** — malformed observations are rejected with `OK false invalid: …`: schema version, `d` ↔ normalized-`u` consistency, `x` ↔ content-hash consistency, URL allowlist, and all hard length caps are enforced at the door
- [x] **Byte-compatible URL normalization & hashing** (§7, §3, §8) — the spec's §13 test vectors run as unit tests (`WebDocumentTest`), so this relay deduplicates identically to every other implementation
- [x] **Structured indexing (relay profile §2)** — observations are extracted into dedicated fields (`WebIndexEntity`: url, host, file extension, title, description, language, content hash, published/observed/first-seen timestamps, source, and the `type`/`platform`/`category`/`network`/`country`/`mime` extension tags) while the signed event stays the source of truth
- [x] **NIP-50 web-search operators (§4)** — `site:`, `domain:`, `url:`, `inurl:`, `title:`, `topic:`, `type:`, `platform:`, `category:`, `network:`, `country:`, `mime:`, `filetype:`, `source:`, `lang:`, `before:`, `after:`, `distinct:domain` / `distinct:author`, each filter with a negated `-op:` form
- [x] **NIP-11 capability advertisement (§5)** — the relay information document carries the `uncaged_index` block (`sip01`, `nip50`, `nip77`, document kinds, operator-declared scope/domains/languages/document types)
- [x] **Index replication (§6 federation)** — optional sync subscribes to kind 39697 on peer index relays, so the phone keeps a live, fully searchable copy of the shared index even offline; WiFi-only and pause-on-limited-network modes included
- [x] **SIP-01 v1.3 forward compatibility** — kind 39697 still requires wire schema `v="1"`; optional `role`/`proto` hints and a kind-39698 `a` pointer are accepted as unknown tags and preserved in the signed event, but this relay does not yet expose them as structured search fields or provide a kind-39698 capability directory.
- [x] Plain NIP-01 filters (`kinds`, `#d`, `#t`, `#u`, `#x`, `#i`, `#k`, `authors`, `since`/`until`) keep working against the same stored events, including NIP-25 kind-17 / NIP-73 external web reactions

Example search, straight from any Nostr client connected to the phone:

```json
["REQ", "search", {
  "kinds": [39697],
  "search": "bitcoin privacy site:github.com lang:en after:2026-01-01",
  "limit": 50
}]
```


# Nostr interop: bookmarks, reactions and trust assertions

This relay keeps the Nostr event store generic rather than special-casing these
client event families. It stores and serves valid events and tags for:

- NIP-25 native reactions (kind 7) and external-content reactions (kind 17).
- NIP-51 global bookmark lists (kind 10003) and categorized bookmark sets
  (kind 30003), including opaque NIP-44-encrypted private list content.
- NIP-B0 public web bookmarks (kind 39701).
- NIP-85 provider lists (kind 10040) and assertion events (kinds 30382–30385).

Generic NIP-01 tag filters are supported for #i and #k, including NIP-73
web identifiers and NIP-25 kind-17 web reactions. This relay does not decrypt
private NIP-51 content and does not calculate or endorse NIP-85 trust ranks.
It remains an independent index/relay participant; SIP-01 kind 39697 remains
unchanged.

# Current Features (Citrine upstream)

- [x] Export database
- [x] Import database
- [x] Export only events from your account
- [x] Manage the relay (port, icon, user, start, stop)
- [x] Broadcast events after coming back online
- [x] Add content resolvers

# Download

[<img src="https://github.com/greenart7c3/Amber/blob/master/assets/zapstore.svg"
alt="Get it on Zap Store"
height="70">](https://zapstore.dev/apps/naddr1qvzqqqr7pvpzqateqake4lc2fn77lflzq30jfpk8uhvtccalc66989er8cdmljceqqtkxmmd9enhyet9deshyaphvvejucmfw3exjmn9hzj8uf)
[<img src="https://github.com/greenart7c3/Amber/blob/master/assets/obtainium.png"
alt="Get it on Obtaininum"
height="70">](https://github.com/ImranR98/Obtainium)
[<img src="https://github.com/machiav3lli/oandbackupx/raw/034b226cea5c1b30eb4f6a6f313e4dadcbb0ece4/badge_github.png" alt="Get it on GitHub"
height="70">](https://github.com/greenart7c3/Citrine/releases)
[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
alt="Get it on F-Droid"
height="70">](https://f-droid.org/packages/com.greenart7c3.citrine/)

# Contributing

[Issues](https://github.com/greenart7c3/Citrine/issues) and [pull requests](https://github.com/greenart7c3/Citrine/pulls) are very welcome.

# Contributors

<a align="center" href="https://github.com/greenart7c3/Citrine/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=greenart7c3/Citrine" />
</a>
