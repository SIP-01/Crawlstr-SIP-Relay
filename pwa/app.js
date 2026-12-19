const DEFAULT_RELAYS = [
  "wss://relay.nostr.band",
  "wss://relay.ditto.pub",
  "wss://relay.noswhere.com",
  "wss://relay.primal.net",
];
const RELAY_STORAGE_KEY = "sip-network-relays-v1";
const SEARCH_TIMEOUT_MS = 7000;
const NIP11_MAX_CHARS = 1024 * 1024;
const NIP11_TIMEOUT_MS = 8000;

const state = {
  relays: loadRelays(),
  results: [],
  installPrompt: null,
};

const byId = (id) => document.getElementById(id);
const navButtons = [...document.querySelectorAll("[data-page]")];
const pagePanels = [...document.querySelectorAll("[data-panel]")];

function normalizeRelayUrl(value) {
  const url = new URL(value.trim());
  if (!["ws:", "wss:"].includes(url.protocol)) {
    throw new Error("Relay URL must use ws:// or wss://.");
  }
  if (!url.hostname || url.username || url.password) {
    throw new Error("Enter a relay URL without embedded credentials.");
  }
  url.hash = "";
  return url.href.replace(/\/$/, "");
}

function loadRelays() {
  try {
    const saved = JSON.parse(localStorage.getItem(RELAY_STORAGE_KEY) || "null");
    if (Array.isArray(saved)) {
      const valid = saved.map((item) => {
        try { return normalizeRelayUrl(item); } catch { return null; }
      }).filter(Boolean);
      return [...new Set(valid)];
    }
  } catch {
    // Invalid local preferences are ignored; the user can reconfigure peers.
  }
  return [...DEFAULT_RELAYS];
}

function saveRelays() {
  localStorage.setItem(RELAY_STORAGE_KEY, JSON.stringify(state.relays));
  renderRelayLists();
}

function showPage(page, updateHistory = true) {
  pagePanels.forEach((panel) => {
    panel.hidden = panel.dataset.panel !== page;
  });
  navButtons.forEach((button) => {
    const active = button.dataset.page === page;
    button.classList.toggle("active", active);
    if (active) button.setAttribute("aria-current", "page");
    else button.removeAttribute("aria-current");
  });
  if (updateHistory) {
    history.pushState(null, "", page === "node" ? location.pathname : `#${page}`);
  }
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function updateConnectionState() {
  const online = navigator.onLine;
  const badge = byId("connection-state");
  badge.dataset.state = online ? "online" : "offline";
  badge.textContent = online ? "Browser online" : "Offline";
}

function renderRelayLists() {
  byId("relay-count").textContent = String(state.relays.length);
  const overview = byId("overview-relays");
  const list = byId("relay-list");
  overview.replaceChildren();
  list.replaceChildren();

  if (state.relays.length === 0) {
    const empty = makeEmptyState("No relays configured.", "Add an independent relay to begin federated search.");
    overview.append(empty.cloneNode(true));
    list.append(empty);
    return;
  }

  state.relays.forEach((relay) => {
    const overviewRow = document.createElement("div");
    overviewRow.className = "peer-row";
    const overviewUrl = document.createElement("span");
    overviewUrl.className = "peer-url";
    overviewUrl.textContent = relay;
    const caption = document.createElement("span");
    caption.className = "peer-caption";
    caption.textContent = "Configured peer";
    const overviewCopy = document.createElement("div");
    overviewCopy.append(overviewUrl, caption);
    overviewRow.append(overviewCopy);
    overview.append(overviewRow);

    const row = document.createElement("div");
    row.className = "peer-row";
    const url = document.createElement("span");
    url.className = "peer-url";
    url.textContent = relay;
    const remove = document.createElement("button");
    remove.className = "remove-peer";
    remove.type = "button";
    remove.textContent = "Remove";
    remove.setAttribute("aria-label", `Remove relay ${relay}`);
    remove.addEventListener("click", () => {
      state.relays = state.relays.filter((item) => item !== relay);
      saveRelays();
    });
    row.append(url, remove);
    list.append(row);
  });
}

function makeEmptyState(title, description) {
  const box = document.createElement("div");
  box.className = "empty-state";
  const strong = document.createElement("strong");
  strong.textContent = title;
  const text = document.createElement("p");
  text.textContent = description;
  box.append(strong, text);
  return box;
}

function safeWebUrl(value) {
  try {
    const url = new URL(value);
    return ["http:", "https:"].includes(url.protocol) ? url.href : null;
  } catch {
    return null;
  }
}

function extractObservation(event) {
  const tags = Array.isArray(event.tags) ? event.tags : [];
  const tagValue = (name) => {
    const tag = tags.find((item) => Array.isArray(item) && item[0] === name);
    return typeof tag?.[1] === "string" ? tag[1] : "";
  };
  const rawUrl = tagValue("u").slice(0, 2048);
  const dTag = tagValue("d").slice(0, 128);
  const source = tagValue("source").slice(0, 256);
  let content = {};
  if (typeof event.content === "string" && event.content.length <= 131072) {
    try {
      const parsed = JSON.parse(event.content || "{}");
      if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) content = parsed;
    } catch {
      content = {};
    }
  }
  const pubkey = typeof event.pubkey === "string" && /^[0-9a-f]{64}$/i.test(event.pubkey)
    ? event.pubkey.toLowerCase()
    : "";
  const url = safeWebUrl(rawUrl);
  return {
    id: typeof event.id === "string" ? event.id : "",
    dTag,
    url,
    host: url ? new URL(url).hostname : "",
    title: typeof content.title === "string" ? content.title.slice(0, 512) : "",
    description: typeof content.description === "string" ? content.description.slice(0, 4096) : "",
    source,
    pubkey,
    indexers: new Set(pubkey ? [pubkey] : []),
    createdAt: Number.isSafeInteger(event.created_at) ? event.created_at : 0,
    relays: new Set(),
  };
}

function searchRelay(relay, query, onEvent) {
  return new Promise((resolve) => {
    let socket;
    let finished = false;
    let sawEose = false;
    const subscriptionId = `sip-${crypto.randomUUID?.() || Math.random().toString(36).slice(2)}`;
    const events = [];
    let timer;

    const finish = (error = null) => {
      if (finished) return;
      finished = true;
      clearTimeout(timer);
      if (socket?.readyState === WebSocket.OPEN) {
        try { socket.send(JSON.stringify(["CLOSE", subscriptionId])); } catch {}
      }
      try { socket?.close(); } catch {}
      resolve({ relay, events, error, sawEose });
    };

    timer = setTimeout(() => finish("Relay timed out before EOSE."), SEARCH_TIMEOUT_MS);

    try {
      socket = new WebSocket(relay);
    } catch {
      finish("Could not open relay WebSocket.");
      return;
    }

    socket.addEventListener("open", () => {
      const filter = { kinds: [39697], limit: 40 };
      if (query.trim()) filter.search = query.trim();
      socket.send(JSON.stringify(["REQ", subscriptionId, filter]));
    });

    socket.addEventListener("message", (message) => {
      let frame;
      try { frame = JSON.parse(message.data); } catch { return; }
      if (!Array.isArray(frame)) return;

      if (frame[0] === "EVENT" && frame[1] === subscriptionId && frame[2]?.kind === 39697) {
        const observation = extractObservation(frame[2]);
        if (observation.url) {
          observation.relays.add(relay);
          events.push(observation);
          onEvent?.(observation);
        }
      } else if (frame[0] === "EOSE" && frame[1] === subscriptionId) {
        sawEose = true;
        finish();
      } else if (frame[0] === "CLOSED" && frame[1] === subscriptionId) {
        finish(typeof frame[2] === "string" ? frame[2] : "Relay closed the subscription.");
      }
    });

    socket.addEventListener("error", () => finish("WebSocket connection failed."));
    socket.addEventListener("close", () => {
      if (!finished) finish("Connection closed before the relay finished the query.");
    });
  });
}

function mergeObservations(observations) {
  const merged = new Map();
  observations.forEach((item) => {
    const key = item.dTag || item.url || item.id;
    const existing = merged.get(key);
    if (!existing) {
      merged.set(key, {
        ...item,
        relays: new Set(item.relays),
        indexers: new Set(item.indexers),
      });
    } else {
      item.relays.forEach((relay) => existing.relays.add(relay));
      item.indexers.forEach((pubkey) => existing.indexers.add(pubkey));
      if (!existing.title && item.title) existing.title = item.title;
      if (!existing.description && item.description) existing.description = item.description;
      if (item.createdAt > existing.createdAt) existing.createdAt = item.createdAt;
    }
  });
  return [...merged.values()].sort((a, b) => b.createdAt - a.createdAt);
}

function renderSearchResults(items) {
  const root = byId("search-results");
  root.replaceChildren();
  if (items.length === 0) {
    root.append(makeEmptyState("No observations returned.", "Try another query or add relays that advertise NIP-50 web index search."));
    return;
  }

  items.forEach((item) => {
    const card = document.createElement("article");
    card.className = "result-card";

    const title = document.createElement("h3");
    title.textContent = item.title || item.host || item.url;
    const link = document.createElement("a");
    link.className = "result-link";
    link.href = item.url;
    link.target = "_blank";
    link.rel = "noopener noreferrer";
    link.textContent = item.url;
    const description = document.createElement("p");
    description.textContent = item.description || "No description was published with this observation.";

    const meta = document.createElement("div");
    meta.className = "result-meta";
    const date = document.createElement("span");
    date.textContent = item.createdAt
      ? new Date(item.createdAt * 1000).toLocaleString()
      : "Unknown observation time";
    const source = document.createElement("span");
    source.textContent = item.source || "Source not specified";
    const indexerCount = document.createElement("span");
    indexerCount.textContent = `Observed by ${item.indexers.size} indexer(s)`;
    const relayCount = document.createElement("span");
    relayCount.textContent = `Seen on ${item.relays.size} relay(s)`;
    meta.append(date, source, indexerCount, relayCount);

    card.append(title, link, description, meta);
    root.append(card);
  });
}

async function runFederatedSearch(query) {
  const button = byId("search-button");
  const status = byId("search-status");
  const relayStatus = byId("search-relay-status");
  button.disabled = true;
  button.textContent = "Searching…";
  status.textContent = `Querying ${state.relays.length} relays…`;
  relayStatus.textContent = "";
  state.results = [];
  renderSearchResults([]);

  if (state.relays.length === 0) {
    status.textContent = "No relays configured. Add peers in Settings.";
    button.disabled = false;
    button.textContent = "Search network";
    return;
  }

  const completed = await Promise.all(state.relays.map((relay) =>
    searchRelay(relay, query, (observation) => {
      state.results.push(observation);
      const current = mergeObservations(state.results);
      byId("result-count").textContent = String(current.length);
      renderSearchResults(current);
    }),
  ));

  const merged = mergeObservations(completed.flatMap((item) => item.events));
  state.results = merged;
  byId("result-count").textContent = String(merged.length);
  renderSearchResults(merged);

  const successful = completed.filter((item) => item.sawEose).length;
  const failed = completed.filter((item) => item.error).length;
  status.textContent = `Found ${merged.length} unique observation(s).`;
  relayStatus.textContent = `${successful} relay(s) completed · ${failed} relay(s) unavailable or timed out`;
  button.disabled = false;
  button.textContent = "Search network";
}

function addRelay(value) {
  const relay = normalizeRelayUrl(value);
  if (state.relays.includes(relay)) throw new Error("That relay is already in your peer list.");
  state.relays = [...state.relays, relay];
  saveRelays();
}

function nip11HttpUrl(value) {
  const url = new URL(value.trim());
  const scheme = url.protocol.toLowerCase();
  if (!["ws:", "wss:", "http:", "https:"].includes(scheme)) {
    throw new Error("Use a ws://, wss://, http:// or https:// relay URL.");
  }
  if (!url.hostname || url.username || url.password) {
    throw new Error("Enter a relay hostname without embedded credentials.");
  }
  url.protocol = scheme === "wss:" || scheme === "https:" ? "https:" : "http:";
  url.search = "";
  url.hash = "";
  return url.href.replace(/\/$/, "");
}

async function inspectNip11(value) {
  const endpoint = nip11HttpUrl(value);
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), NIP11_TIMEOUT_MS);
  try {
    const response = await fetch(endpoint, {
      headers: { Accept: "application/nostr+json" },
      credentials: "omit",
      cache: "no-store",
      redirect: "error",
      signal: controller.signal,
    });
    if (!response.ok) throw new Error(`Relay returned HTTP ${response.status}.`);
    const body = await response.text();
    if (body.length > NIP11_MAX_CHARS) throw new Error("NIP-11 document exceeds the 1 MB safety limit.");
    const info = JSON.parse(body);
    const nips = Array.isArray(info.supported_nips)
      ? info.supported_nips.filter((item) => Number.isInteger(item))
      : [];
    return {
      endpoint,
      name: typeof info.name === "string" ? info.name : "",
      description: typeof info.description === "string" ? info.description : "",
      software: typeof info.software === "string" ? info.software : "",
      version: typeof info.version === "string" ? info.version : "",
      supportedNips: nips,
      hasNip50: nips.includes(50) || info.uncaged_index?.nip50 === true,
      hasSip01: info.uncaged_index?.sip01 === true || Array.isArray(info.uncaged_index?.document_kinds),
    };
  } catch (error) {
    if (error?.name === "AbortError") {
      throw new Error("Relay did not return its NIP-11 document within 8 seconds.");
    }
    throw error;
  } finally {
    clearTimeout(timeout);
  }
}

function renderInspectInfo(info) {
  const root = byId("inspect-result");
  root.replaceChildren();
  const card = document.createElement("article");
  card.className = "inspect-card";
  const title = document.createElement("h3");
  title.textContent = info.name || info.endpoint;
  card.append(title);
  if (info.description) {
    const desc = document.createElement("p");
    desc.className = "muted";
    desc.textContent = info.description;
    card.append(desc);
  }

  const rows = [
    ["NIP-11 endpoint", info.endpoint],
    ["Software", info.software || "Not advertised"],
    ["Version", info.version || "Not advertised"],
    ["Supported NIPs", info.supportedNips.join(", ") || "Not advertised"],
    ["NIP-50 search", info.hasNip50 ? "Advertised" : "Not advertised"],
    ["SIP-01 index", info.hasSip01 ? "Advertised" : "Not advertised"],
  ];
  rows.forEach(([label, value]) => {
    const row = document.createElement("div");
    row.className = "result-meta";
    const key = document.createElement("strong");
    key.textContent = `${label}: `;
    const val = document.createElement("span");
    val.textContent = value;
    row.append(key, val);
    card.append(row);
  });
  root.append(card);
}

function setInspectError(message) {
  const root = byId("inspect-result");
  root.replaceChildren(makeEmptyState("Relay inspection failed.", message));
}

navButtons.forEach((button) => {
  button.addEventListener("click", () => showPage(button.dataset.page));
});
document.querySelectorAll("[data-go]").forEach((button) => {
  button.addEventListener("click", () => showPage(button.dataset.go));
});

byId("search-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  await runFederatedSearch(byId("search-query").value);
});

byId("relay-form").addEventListener("submit", (event) => {
  event.preventDefault();
  try {
    addRelay(byId("relay-url").value);
    byId("relay-url").value = "";
  } catch (error) {
    window.alert(error.message);
  }
});

byId("inspect-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const button = byId("inspect-button");
  button.disabled = true;
  button.textContent = "Inspecting…";
  byId("inspect-result").replaceChildren(makeEmptyState("Inspecting relay…", "Fetching the NIP-11 information document."));
  try {
    const info = await inspectNip11(byId("inspect-relay-url").value);
    renderInspectInfo(info);
  } catch (error) {
    setInspectError(error.message || "The relay could not be inspected.");
  } finally {
    button.disabled = false;
    button.textContent = "Inspect NIP-11";
  }
});

window.addEventListener("online", updateConnectionState);
window.addEventListener("offline", updateConnectionState);
window.addEventListener("popstate", () => {
  const page = location.hash.slice(1);
  showPage(
    pagePanels.some((panel) => panel.dataset.panel === page) ? page : "node",
    false,
  );
});
window.addEventListener("beforeinstallprompt", (event) => {
  event.preventDefault();
  state.installPrompt = event;
  byId("install-button").hidden = false;
});
byId("install-button").addEventListener("click", async () => {
  if (!state.installPrompt) return;
  state.installPrompt.prompt();
  await state.installPrompt.userChoice;
  state.installPrompt = null;
  byId("install-button").hidden = true;
});

if ("serviceWorker" in navigator && location.protocol.startsWith("http")) {
  navigator.serviceWorker.register("./sw.js").catch(() => {
    // The app remains usable online even when service-worker registration is blocked.
  });
}

const initialPage = location.hash.slice(1);
showPage(pagePanels.some((panel) => panel.dataset.panel === initialPage) ? initialPage : "node", false);
renderRelayLists();
updateConnectionState();
