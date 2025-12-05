@file:OptIn(ExperimentalMaterial3Api::class)

package com.haris.iptvplayer

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Kategorije kanala (naša logika)
enum class ChannelGroup(val label: String) {
    ALL("Svi"),
    SPORTS("Sport"),
    MOVIES("Film"),
    KIDS("Djeca"),
    DOCUMENTARY("Dokumentarni"),
    NEWS("Vijesti"),
    OTHER("Ostalo")
}

@Composable
fun ChannelListScreen(
    channels: List<Channel>,
    onChannelClick: (Channel) -> Unit
) {
    val context = LocalContext.current

    // stanje za pretragu
    var searchQuery by remember { mutableStateOf("") }

    // stanje za izabranu kategoriju
    var selectedGroup by remember { mutableStateOf(ChannelGroup.ALL) }

    // filtriranje po pretrazi + kategoriji
    val filteredChannels = remember(searchQuery, selectedGroup, channels) {
        val q = searchQuery.trim()

        channels.filter { ch ->
            val matchesSearch =
                q.isBlank() ||
                        ch.name.contains(q, ignoreCase = true) ||
                        ch.id.contains(q, ignoreCase = true)

            val group = classifyChannel(ch)

            val matchesGroup =
                selectedGroup == ChannelGroup.ALL || group == selectedGroup

            matchesSearch && matchesGroup
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Lista kanala (${channels.size})"
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 🔎 SEARCH BAR
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Pretraga kanala") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true
            )

            // 🧩 RED KATEGORIJA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelGroup.values().forEach { group ->
                    TextButton(
                        onClick = { selectedGroup = group }
                    ) {
                        Text(
                            text = group.label,
                            fontWeight = if (group == selectedGroup) FontWeight.Bold else FontWeight.Normal,
                            color = if (group == selectedGroup)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (filteredChannels.isEmpty()) {
                // Nema rezultata
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Nema kanala za prikaz.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    items(filteredChannels, key = { it.id }) { channel ->
                        ChannelRow(
                            channel = channel,
                            onClick = {
                                Toast.makeText(
                                    context,
                                    "Kliknuo si: ${channel.name}",
                                    Toast.LENGTH_SHORT
                                ).show()

                                onChannelClick(channel)
                            }
                        )
                        Divider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(
    channel: Channel,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "ID: ${channel.id}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// Funkcija koja logički svrstava kanal u kategoriju na osnovu imena
fun classifyChannel(channel: Channel): ChannelGroup {
    val name = channel.name.lowercase()

    // sport
    if (listOf("sport", "arena", "sportklub", "sk ", "espn", "nba", "bein").any { it in name }) {
        return ChannelGroup.SPORTS
    }

    // filmovi
    if (listOf("film", "movie", "hbo", "cinema", "cinemax", "fox movies").any { it in name }) {
        return ChannelGroup.MOVIES
    }

    // djeca
    if (listOf("cartoon", "nick", "mini", "junior", "disney", "boomerang", "baby", "kid").any { it in name }) {
        return ChannelGroup.KIDS
    }

    // vijesti
    if (listOf("news", "vijest", "n1", "al jazeera", "cnn", "bbc", "euronews").any { it in name }) {
        return ChannelGroup.NEWS
    }

    // dokumentarni
    if (listOf("history", "discovery", "nat geo", "geographic", "viasat", "animal planet").any { it in name }) {
        return ChannelGroup.DOCUMENTARY
    }

    return ChannelGroup.OTHER
}
