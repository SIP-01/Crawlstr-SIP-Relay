# SIP Network PWA

A static, installable browser companion for the SIP-01 ecosystem.

## Features

- Responsive SIP Network shell with offline application-shell caching.
- Federated kind 39697 search over user-configured Nostr relays using NIP-50, alongside a direct launch point for 0xSearchstr.
- Deduplication of observations by SIP-01 addressable document identity.
- Relay NIP-11 inspector with NIP-50 and SIP-01 capability detection.
- Launch points for Crawlstr v3 and Indexstr v3.
- Relay configuration stored locally in this browser.

## Runtime boundaries

The PWA is a browser client. It does not run a persistent WebSocket relay, does not claim to keep crawling after the browser is suspended, and does not store Nostr private keys. Run the native Android relay as a foreground service or use a headless VPS/Umbrel node for continuous execution.

Search requests send the entered query to each selected relay as a NIP-50 filter. The query is not published as a Nostr event, but each queried relay can see it. NIP-11 inspection may be blocked by a relay's CORS policy; the native Android relay inspector avoids that browser limitation.

## Deploy

Set the Vercel project root directory to `pwa` and deploy as a static site. The included `vercel.json` sets security headers. Any HTTPS static host that serves the manifest and service worker from the same origin can host the PWA.

For local testing, serve this directory over HTTP (for example, with `python3 -m http.server 8080`) and open `http://localhost:8080`. Service workers do not run from `file://`.

## Protocol

Search sends a Nostr REQ containing `kinds: [39697]` and an optional NIP-50 `search` term. Each returned event is treated as untrusted data and rendered using DOM text nodes. Results are deduplicated by the SIP-01 `d` tag and source relays are counted independently.
