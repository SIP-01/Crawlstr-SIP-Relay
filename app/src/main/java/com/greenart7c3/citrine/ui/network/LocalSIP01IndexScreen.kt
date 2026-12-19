package com.greenart7c3.citrine.ui.network

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greenart7c3.citrine.database.AppDatabase
import com.greenart7c3.citrine.database.WebIndexEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun LocalSIP01IndexScreen(
    database: AppDatabase,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val documentsFlow = remember(query) {
        database.webIndexDao().searchDocuments(query.trim())
    }
    val documents by documentsFlow.collectAsStateWithLifecycle(
        initialValue = emptyList<WebIndexEntity>(),
    )
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Local SIP-01 index",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "The most recent 200 observations stored by this relay.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                label = { Text("Search title, description or URL") },
                singleLine = true,
            )
            Text(
                text = "${documents.size} results",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (documents.isEmpty()) {
            Text(
                text = if (query.isBlank()) {
                    "No SIP-01 observations are stored yet. Enable index replication or connect a crawler."
                } else {
                    "No local observations match this search."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = documents,
                    key = { it.id },
                ) { document ->
                    LocalIndexDocumentCard(
                        document = document,
                        onOpen = {
                            val uri = runCatching { Uri.parse(document.url) }.getOrNull()
                            if (uri != null &&
                                (uri.scheme == "https" || uri.scheme == "http")
                            ) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, uri),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalIndexDocumentCard(
    document: WebIndexEntity,
    onOpen: () -> Unit,
) {
    val observedAt = remember(document.observedAt) {
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(document.observedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = document.title.ifBlank { document.host },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = document.host,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = document.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (!document.description.isNullOrBlank()) {
                Text(
                    text = document.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = document.source ?: "Unknown indexer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = observedAt,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
