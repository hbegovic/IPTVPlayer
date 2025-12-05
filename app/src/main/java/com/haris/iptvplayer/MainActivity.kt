package com.haris.iptvplayer

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Jednostavan model ekrana
sealed class Screen {
    object Login : Screen()
    object ChannelList : Screen()
    data class Player(val channel: Channel) : Screen()
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }

    when (val screen = currentScreen) {
        is Screen.Login -> {
            LoginScreen(
                onLoginSuccess = { newChannels ->
                    channels = newChannels
                    currentScreen = Screen.ChannelList
                }
            )
        }

        is Screen.ChannelList -> {
            ChannelListScreen(
                channels = channels,
                onChannelClick = { channel ->
                    currentScreen = Screen.Player(channel)
                }
            )
        }

        is Screen.Player -> {
            PlayerScreen(
                channel = screen.channel,
                onBack = {
                    currentScreen = Screen.ChannelList
                }
            )
        }
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: (List<Channel>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var server by remember { mutableStateOf("http://live.1389.pro:80") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "IPTV Login",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = server,
            onValueChange = { server = it },
            label = { Text("Server URL") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (server.isBlank() || username.isBlank() || password.isBlank()) {
                    Toast.makeText(
                        context,
                        "Popuni sva polja",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    isLoading = true

                    scope.launch {
                        try {
                            val api = XtreamClient.create(server.trim())

                            // 1) LOGIN – sirovi tekst
                            val loginText = api.getUserInfoRaw(
                                username.trim(),
                                password.trim()
                            ).string()

                            val isActive =
                                loginText.contains("\"status\":\"Active\"", ignoreCase = true) ||
                                        loginText.contains("'status':'Active'", ignoreCase = true)

                            if (isActive) {

                                // 2) LISTA KANALA – sirovi tekst
                                val streamsText = api.getLiveStreamsRaw(
                                    username.trim(),
                                    password.trim()
                                ).string()

                                Log.d(
                                    "IPTV_DEBUG",
                                    "streamsText (prvih 500 char): ${streamsText.take(500)}"
                                )

                                // Parsiramo tekst u listu kanala (regex varijanta)
                                val channels = parseStreamsText(
                                    streamsText = streamsText,
                                    server = server,
                                    username = username,
                                    password = password
                                )

                                Log.d("IPTV_DEBUG", "Broj parsiranih kanala: ${channels.size}")
                                channels.take(5).forEach { ch ->
                                    Log.d(
                                        "IPTV_DEBUG",
                                        "Channel -> id=${ch.id}, name=${ch.name}, url=${ch.url}"
                                    )
                                }

                                if (channels.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        "Login uspješan, ali nema kanala.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Login uspješan! Kanala: ${channels.size}",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    onLoginSuccess(channels)
                                }

                            } else {
                                Toast.makeText(
                                    context,
                                    "Login neuspio ili račun nije aktivan.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }

                        } catch (e: Exception) {
                            e.printStackTrace()
                            Toast.makeText(
                                context,
                                "Greška: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        } finally {
                            isLoading = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier
                            .size(20.dp)
                            .padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                    Text("Provjera...")
                }
            } else {
                Text("Login")
            }
        }
    }
}