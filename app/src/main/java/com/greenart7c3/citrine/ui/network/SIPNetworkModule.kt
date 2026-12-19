package com.greenart7c3.citrine.ui.network

/**
 * First-party SIP Network modules. Search is deliberately the 0xSearchstr product;
 * Crawlstr and Indexstr remain their own first-party applications and job engines.
 */
enum class SIPNetworkModule(
    val route: String,
    val title: String,
    val url: String,
    val host: String,
    val description: String,
    val runtimeNote: String,
) {
    CRAWLSTR(
        route = "Crawlstr",
        title = "Crawlstr",
        url = "https://crawlstr.shakespeare.wtf",
        host = "crawlstr.shakespeare.wtf",
        description = "Scout the web and publish signed SIP-01 observations.",
        runtimeNote = "Crawlstr v3 browser engine · its crawl queue and per-device indexer identity stay with the first-party app.",
    ),
    SEARCH(
        route = "Search",
        title = "0xSearchstr",
        url = "https://0xSearchstr.shakespeare.wtf",
        host = "0xsearchstr.shakespeare.wtf",
        description = "Search the shared SIP-01 index and public web providers with 0xSearchstr.",
        runtimeNote = "0xSearchstr federated search · this is not Dsearch.",
    ),
    INDEXSTR(
        route = "Indexstr",
        title = "Indexstr",
        url = "https://indexstr-v3.vercel.app",
        host = "indexstr-v3.vercel.app",
        description = "Contribute independent indexing capacity to the shared SIP-01 network.",
        runtimeNote = "Indexstr v3 distributed indexer · its indexing queue, sharding and device identity stay with the first-party app.",
    ),
    ;

    companion object {
        fun forRoute(route: String?): SIPNetworkModule? =
            values().firstOrNull { it.route == route }
    }
}

/** Only the exact first-party host for a module is allowed to remain in its WebView. */
fun isTrustedSIPNetworkHost(module: SIPNetworkModule, host: String?): Boolean =
    host?.equals(module.host, ignoreCase = true) == true
