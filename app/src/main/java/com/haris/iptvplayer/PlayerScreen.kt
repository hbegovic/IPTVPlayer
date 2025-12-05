@file:OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)

package com.haris.iptvplayer

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@Composable
fun PlayerScreen(
    channel: Channel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalContext.current as? Activity

    // veći buffer da manje štopa
    val loadControl = remember {
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                10_000, // min buffer
                60_000, // max buffer
                2_000,
                5_000
            )
            .build()
    }

    // Jedan ExoPlayer instance za oba moda (normal + fullscreen)
    val exoPlayer = remember(channel.url) {
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build().apply {
                val mediaItem = MediaItem.fromUri(channel.url)
                setMediaItem(mediaItem)
                prepare()
                playWhenReady = true
            }
    }

    // release player kad izađemo sa ekrana
    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    // startamo u NORMAL modu
    var isFullScreen by remember { mutableStateOf(false) }

    // da li su vidljive kontrole u fullscreen modu
    var controlsVisible by remember { mutableStateOf(false) }

    if (isFullScreen) {
        // 🔒 fullscreen: landscape + sakrij status / nav bar
        DisposableEffect(Unit) {
            val previousOrientation = activity?.requestedOrientation
            val window = activity?.window

            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

            onDispose {
                activity?.requestedOrientation =
                    previousOrientation ?: ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

                if (window != null) {
                    val controller = WindowInsetsControllerCompat(window, window.decorView)
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    WindowCompat.setDecorFitsSystemWindows(window, true)
                }
            }
        }

        // 🔳 FULLSCREEN MOD – tap na ekran pali/gasi kontrole
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // sam video
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // overlay koji hvata tap i crta kontrole
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { controlsVisible = !controlsVisible }
            ) {
                if (controlsVisible) {
                    // back
                    IconButton(
                        onClick = { onBack() },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Nazad",
                            tint = Color.White
                        )
                    }

                    // exit fullscreen
                    IconButton(
                        onClick = {
                            isFullScreen = false
                            controlsVisible = false
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Izađi iz fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    } else {
        // 📺 NORMALNI MOD – kao ranije: app bar + player 16:9
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = channel.name) },
                    navigationIcon = {
                        IconButton(onClick = { onBack() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Nazad"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            isFullScreen = true
                            controlsVisible = false
                        }) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen"
                            )
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(vertical = 16.dp)
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Gledaš kanal:",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "URL streama:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Text(
                    text = channel.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
        }
    }
}
