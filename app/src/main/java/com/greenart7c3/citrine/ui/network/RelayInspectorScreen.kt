package com.greenart7c3.citrine.ui.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_NIP11_CHARS = 1024 * 1024

private data class RelayInformation(
    val endpoint: String,
    val name: String?,
    val description: String?,
    val software: String?,
    val version: String?,
    val pubkey: String?,
    val contact: String?,
    val supportedNips: List<Int>,
    val hasNip50: Boolean,
    val hasSip01: Boolean,
)

@Composable
fun RelayInspectorScreen(
    modifier: Modifier = Modifier,
) {
    var relayInput by remember { mutableStateOf("wss://relay.damus.io") }
    var relayInformation by remember { mutableStateOf<RelayInformation?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Relay discovery",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Inspect a relay's NIP-11 document and check its advertised Nostr and SIP-01 capabilities.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = relayInput,
            onValueChange = { relayInput = it },
            label = { Text("Relay WebSocket URL") },
            placeholder = { Text("wss://relay.example") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(
            enabled = !isLoading && relayInput.isNotBlank(),
            onClick = {
                isLoading = true
                error = null
                relayInformation = null
                scope.launch {
                    try {
                        relayInformation = inspectRelay(relayInput)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message ?: "Relay inspection failed."
                    } finally {
                        isLoading = false
                    }
                }
            },
        ) {
            Text("Inspect relay")
        }
        if (isLoading) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator()
                Text("Fetching relay information…")
            }
        }
        error?.let {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        relayInformation?.let { info ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = info.name ?: info.endpoint,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    info.description?.let {
                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                    }
                    InfoLine("NIP-11 endpoint", info.endpoint)
                    InfoLine("Software", info.software ?: "Not advertised")
                    InfoLine("Version", info.version ?: "Not advertised")
                    InfoLine("Pubkey", info.pubkey ?: "Not advertised")
                    InfoLine("Contact", info.contact ?: "Not advertised")
                    InfoLine("NIPs", info.supportedNips.joinToString().ifBlank { "Not advertised" })
                    InfoLine("NIP-50 search", if (info.hasNip50) "Advertised" else "Not advertised")
                    InfoLine("SIP-01 index", if (info.hasSip01) "Advertised" else "Not advertised")
                }
            }
        }
    }
}

@Composable
private fun InfoLine(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text = value, style = MaterialTheme.typography.bodySmall)
    }
}

internal fun nip11HttpEndpoint(input: String): String {
    require(input.length <= 2048) { "Relay URL is too long." }
    val parsed = runCatching { URI(input.trim()) }
        .getOrElse { throw IllegalArgumentException("Enter a valid relay URL.") }
    val httpScheme = when (parsed.scheme?.lowercase()) {
        "wss", "https" -> "https"
        "ws", "http" -> "http"
        else -> throw IllegalArgumentException("Use a ws://, wss://, http:// or https:// relay URL.")
    }
    if (parsed.host.isNullOrBlank() || parsed.rawUserInfo != null) {
        throw IllegalArgumentException("Enter a valid relay hostname without embedded credentials.")
    }
    val authority = parsed.rawAuthority
        ?: throw IllegalArgumentException("Enter a valid relay hostname.")
    return "$httpScheme://$authority${parsed.rawPath.orEmpty()}".trimEnd('/')
}

private suspend fun inspectRelay(input: String): RelayInformation = withContext(Dispatchers.IO) {
    val endpoint = nip11HttpEndpoint(input)
    val connection = URL(endpoint).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/nostr+json")
        connection.setRequestProperty("User-Agent", "SIP-Network-Relay-Inspector/1.0")

        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            throw IllegalStateException("Relay returned HTTP $responseCode.")
        }
        val stream = connection.inputStream
        val body = stream.bufferedReader().use { reader ->
            val output = StringBuilder()
            val buffer = CharArray(4096)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                if (output.length + count > MAX_NIP11_CHARS) {
                    throw IllegalStateException("NIP-11 response exceeds the 1 MB safety limit.")
                }
                output.append(buffer, 0, count)
            }
            output.toString()
        }
        val json = JSONObject(body)
        val nipsJson = json.optJSONArray("supported_nips") ?: JSONArray()
        val nips = buildList {
            for (index in 0 until nipsJson.length()) {
                val nip = nipsJson.optInt(index, -1)
                if (nip >= 0) add(nip)
            }
        }
        val indexCapabilities = json.optJSONObject("uncaged_index")
        RelayInformation(
            endpoint = endpoint,
            name = json.optString("name").takeIf { it.isNotBlank() && it != "null" },
            description = json.optString("description").takeIf { it.isNotBlank() && it != "null" },
            software = json.optString("software").takeIf { it.isNotBlank() && it != "null" },
            version = json.optString("version").takeIf { it.isNotBlank() && it != "null" },
            pubkey = json.optString("pubkey").takeIf { it.isNotBlank() && it != "null" },
            contact = json.optString("contact").takeIf { it.isNotBlank() && it != "null" },
            supportedNips = nips,
            hasNip50 = 50 in nips || indexCapabilities?.optBoolean("nip50", false) == true,
            hasSip01 = indexCapabilities?.optBoolean("sip01", false) == true ||
                indexCapabilities?.has("document_kinds") == true,
        )
    } finally {
        connection.disconnect()
    }
}
