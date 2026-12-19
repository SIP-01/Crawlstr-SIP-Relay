package com.greenart7c3.citrine.ui.network

/**
 * Browser modules are the actual first-party Crawlstr and Indexstr applications.
 *
 * Their browser runtimes own their IndexedDB queues and per-device indexer keys.
 * The Android shell deliberately does not reimplement or duplicate those stores.
 */
enum class SIPNetworkModule(
    val title: String,
    val url: String,
    val host: String,
    val description: String,
    val runtimeNote: String,
) {
    CRAWLSTR(
        title = "Crawlstr",
        url = "https://crawlstr.shakespeare.wtf",
        host = "crawlstr.shakespeare.wtf",
        description = "Scout the web and publish signed SIP-01 observations.",
        runtimeNote = "Browser crawler · keep this screen active while crawling. Android may pause browser work when the app is backgrounded.",
    ),
    SEARCH(
        title = "Search",
        url = "https://0xSearchstr.shakespeare.wtf",
        host = "0xsearchstr.shakespeare.wtf",
        description = "Search the shared SIP-01 index and public web providers.",
        runtimeNote = "Federated search · your query stays in the browser; published index observations contain public page metadata, not your search terms.",
    ),
    INDEXSTR(
        title = "Indexstr",
        url = "https://indexstr-v3.vercel.app",
        host = "indexstr-v3.vercel.app",
        description = "Contribute spare capacity to the distributed SIP-01 indexing network.",
        runtimeNote = "Browser indexing node · its queue and per-device indexer identity are stored by the web app on this device.",
    ),
}

/** Only the exact first-party host for a module is allowed to remain in its WebView. */
fun isTrustedSIPNetworkHost(
    module: SIPNetworkModule,
    host: String?,
): Boolean {
    return host?.equals(module.host, ignoreCase = true) == true
}
