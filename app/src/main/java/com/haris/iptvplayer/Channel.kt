package com.haris.iptvplayer

import android.util.Log

data class Channel(
    val id: String,
    val name: String,
    val url: String
)

/**
 * Parsira bilo kakav Xtream odgovor koji u sebi sadrži
 * "name":"NEKI KANAL" i "stream_id":123
 *
 * Ne oslanja se na validan JSON, nego regex hvata parove (name, stream_id)
 * bilo gdje u tekstu.
 */
fun parseStreamsText(
    streamsText: String,
    server: String,
    username: String,
    password: String
): List<Channel> {

    val channels = mutableListOf<Channel>()

    // Regex:
    // "name" : "NEKI KANAL"  ...  "stream_id" : 123
    val pattern = Regex(
        """"name"\s*:\s*"([^"]+?)".+?"stream_id"\s*:\s*"?([0-9]+)"?""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    val cleanServer = server.trim().trimEnd('/')
    val cleanUser = username.trim()
    val cleanPass = password.trim()

    val matches = pattern.findAll(streamsText).toList()

    Log.d("IPTV_DEBUG", "Pronađeno ${matches.size} match-eva za name/stream_id regex")

    for (match in matches) {
        val name = match.groupValues[1]
        val streamId = match.groupValues[2]

        val url = "$cleanServer/live/$cleanUser/$cleanPass/$streamId.ts"

        channels.add(
            Channel(
                id = streamId,
                name = name,
                url = url
            )
        )
    }

    return channels
}
