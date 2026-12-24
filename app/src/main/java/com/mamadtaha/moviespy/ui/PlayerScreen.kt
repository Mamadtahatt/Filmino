package com.mamadtaha.moviespy.ui

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.util.TypedValue
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.mamadtaha.moviespy.data.WatchStore
import kotlinx.coroutines.delay

private data class SubtitleSettings(
    val language: String = "fa",
    val textSize: Float = 18f,
    val textColor: Int = AndroidColor.WHITE,
    val backgroundColor: Int = AndroidColor.argb(160, 0, 0, 0)
)

private fun loadSubtitleSettings(context: Context): SubtitleSettings {
    val prefs = context.getSharedPreferences("subtitle_settings", Context.MODE_PRIVATE)
    return SubtitleSettings(
        language = prefs.getString("language", "fa") ?: "fa",
        textSize = prefs.getFloat("text_size", 18f),
        textColor = prefs.getInt("text_color", AndroidColor.WHITE),
        backgroundColor = prefs.getInt("background_color", AndroidColor.argb(160, 0, 0, 0))
    )
}

private fun saveSubtitleSettings(context: Context, settings: SubtitleSettings) {
    context.getSharedPreferences("subtitle_settings", Context.MODE_PRIVATE).edit()
        .putString("language", settings.language)
        .putFloat("text_size", settings.textSize)
        .putInt("text_color", settings.textColor)
        .putInt("background_color", settings.backgroundColor)
        .apply()
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

@Composable
fun PlayerScreen(url: String, title: String, quality: String, watchKey: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(loadSubtitleSettings(context)) }
    var settingsOpen by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var subtitleLanguages by remember { mutableStateOf<List<String>>(emptyList()) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightness by remember {
        val current = (context as? Activity)?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0f..1f) current else 0.5f)
    }
    var volume by remember {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max)
    }
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var gestureTick by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableIntStateOf(0) }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            val resumePosition = WatchStore.savedPosition(context, watchKey)
            setMediaItem(MediaItem.fromUri(url), resumePosition)
            prepare()
            playWhenReady = true
        }
    }

    fun saveProgress() {
        WatchStore.saveProgress(
            context, watchKey,
            player.currentPosition.coerceAtLeast(0),
            player.duration.coerceAtLeast(0)
        )
    }

    fun applySubtitleStyle() {
        playerViewRef?.subtitleView?.apply {
            setApplyEmbeddedStyles(false)
            setApplyEmbeddedFontSizes(false)
            setStyle(
                CaptionStyleCompat(
                    settings.textColor,
                    settings.backgroundColor,
                    AndroidColor.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_NONE,
                    AndroidColor.TRANSPARENT,
                    null
                )
            )
            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.textSize)
        }
    }

    fun applyLanguage() {
        val builder = player.trackSelectionParameters.buildUpon()
        if (settings.language == "off") {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setPreferredTextLanguage(settings.language)
        }
        player.trackSelectionParameters = builder.build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) saveProgress()
            }
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) duration = player.duration.coerceAtLeast(0)
            }
            override fun onPlayerError(error: PlaybackException) {
                errorText = "پخش این لینک ممکن نشد. کیفیت دیگری را امتحان کنید."
                isBuffering = false
            }
            override fun onTracksChanged(tracks: Tracks) {
                subtitleLanguages = tracks.groups
                    .filter { it.type == C.TRACK_TYPE_TEXT }
                    .flatMap { group ->
                        (0 until group.length).mapNotNull { group.getTrackFormat(it).language }
                    }
                    .distinct()
            }
        }
        player.addListener(listener)
        onDispose {
            saveProgress()
            player.removeListener(listener)
            player.release()
        }
    }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // True fullscreen: hide the status bar and system navigation buttons
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, it.decorView)
        }
        controller?.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity != null && previous != null) activity.requestedOrientation = previous
        }
    }

    LaunchedEffect(settings) {
        saveSubtitleSettings(context, settings)
        applyLanguage()
        applySubtitleStyle()
    }

    LaunchedEffect(player) {
        var ticks = 0
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            if (player.duration > 0) duration = player.duration
            ticks++
            if (ticks % 10 == 0) saveProgress()
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, controlsTick, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(10_000)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureTick) {
        if (gestureTick > 0) {
            delay(900)
            gestureLabel = null
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                    playerViewRef = this
                }
            },
            update = { view ->
                playerViewRef = view
                applySubtitleStyle()
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && errorText == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Accent)
        }
        errorText?.let {
            Text(
                it, color = Color.White, fontFamily = Vazir,
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            )
        }

        // Tap the screen to show/hide the controls
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures {
                    controlsVisible = !controlsVisible
                    controlsTick++
                }
            }
        )
        // Vertical drag on the left side: screen brightness
        Box(
            Modifier.align(AbsoluteAlignment.CenterLeft).fillMaxHeight(0.62f).width(96.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        brightness = (brightness - dragAmount / 700f).coerceIn(0.01f, 1f)
                        (context as? Activity)?.window?.let { window ->
                            window.attributes = window.attributes.apply {
                                screenBrightness = brightness
                            }
                        }
                        gestureLabel = "نور ${(brightness * 100).toInt()}٪"
                        gestureTick++
                    }
                }
        )
        // Vertical drag on the right side: volume
        Box(
            Modifier.align(AbsoluteAlignment.CenterRight).fillMaxHeight(0.62f).width(96.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        volume = (volume - dragAmount / 700f).coerceIn(0f, 1f)
                        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        audioManager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (volume * max).toInt().coerceIn(0, max), 0
                        )
                        gestureLabel = "صدا ${(volume * 100).toInt()}٪"
                        gestureTick++
                    }
                }
        )
        gestureLabel?.let { label ->
            Row(
                Modifier.align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (label.startsWith("نور")) Icons.Filled.Brightness6 else Icons.Filled.VolumeUp,
                    null, tint = Color.White, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(label, color = Color.White, fontFamily = Vazir, fontSize = 14.sp)
            }
        }

        if (controlsVisible) Column(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت", tint = Color.White) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontFamily = Vazir,
                        fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                    if (quality.isNotBlank()) {
                        Text(quality, color = Color.White.copy(alpha = 0.75f),
                            fontFamily = Vazir, fontSize = 12.sp)
                    }
                }
                IconButton(
                    onClick = { settingsOpen = true },
                    modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) { Icon(Icons.Filled.Settings, "تنظیمات زیرنویس", tint = Color.White) }
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val target = player.currentPosition + 10_000
                        player.seekTo(if (duration > 0) target.coerceAtMost(duration) else target)
                    },
                    modifier = Modifier.size(54.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) { Icon(Icons.Filled.Forward10, "۱۰ ثانیه جلو", tint = Color.White, modifier = Modifier.size(30.dp)) }
                Spacer(Modifier.width(22.dp))
                IconButton(
                    onClick = { if (player.isPlaying) player.pause() else player.play() },
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(Accent)
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        if (isPlaying) "توقف" else "پخش",
                        tint = Color.White, modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(Modifier.width(22.dp))
                IconButton(
                    onClick = { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)) },
                    modifier = Modifier.size(54.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) { Icon(Icons.Filled.Replay10, "۱۰ ثانیه عقب", tint = Color.White, modifier = Modifier.size(30.dp)) }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(duration), color = Color.White, fontFamily = Vazir, fontSize = 12.sp)
                // Right-to-left seek bar: starts on the right, progresses to the left
                Slider(
                    value = if (duration > 0) 1f - position.toFloat() / duration else 1f,
                    onValueChange = { inverted ->
                        if (duration > 0) {
                            val target = ((1f - inverted) * duration).toLong()
                            position = target
                            player.seekTo(target)
                        }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Accent,
                        activeTrackColor = Color.White.copy(alpha = 0.35f),
                        inactiveTrackColor = Accent
                    )
                )
                Text(formatTime(position), color = Color.White, fontFamily = Vazir, fontSize = 12.sp)
            }
        }
    }

    if (settingsOpen) {
        SubtitleSettingsDialog(
            settings = settings,
            availableLanguages = subtitleLanguages,
            onChange = { settings = it },
            onDismiss = { settingsOpen = false }
        )
    }
}

@Composable
private fun SubtitleSettingsDialog(
    settings: SubtitleSettings,
    availableLanguages: List<String>,
    onChange: (SubtitleSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val textColors = listOf(
        "سفید" to AndroidColor.WHITE,
        "زرد" to AndroidColor.YELLOW,
        "فیروزه‌ای" to AndroidColor.CYAN,
        "سبز" to AndroidColor.GREEN
    )
    val backgroundColors = listOf(
        "بدون پس‌زمینه" to AndroidColor.TRANSPARENT,
        "مشکی" to AndroidColor.argb(160, 0, 0, 0),
        "سفید" to AndroidColor.argb(160, 255, 255, 255),
        "بنفش" to AndroidColor.argb(160, 124, 58, 237)
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = BgNavy),
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
        ) {
            Column(
                Modifier.padding(20.dp).verticalScroll(rememberScrollState())
            ) {
                Text("تنظیمات زیرنویس", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))

                Text("زبان زیرنویس", fontFamily = Vazir, fontWeight = FontWeight.Bold, color = TextMain)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("fa" to "فارسی", "en" to "English", "off" to "خاموش").forEach { (code, label) ->
                        FilterChip(
                            selected = settings.language == code,
                            onClick = { onChange(settings.copy(language = code)) },
                            label = { Text(label, fontFamily = Vazir) }
                        )
                    }
                }
                if (availableLanguages.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "زیرنویس جاسازی‌شده‌ای در این فایل نیست.",
                        fontFamily = Vazir, color = TextMuted, fontSize = 13.sp
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "زبان‌های موجود در فایل: ${availableLanguages.joinToString("، ")}",
                        fontFamily = Vazir, color = TextMuted, fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    "اندازه متن: ${settings.textSize.toInt()}",
                    fontFamily = Vazir, fontWeight = FontWeight.Bold, color = TextMain
                )
                Slider(
                    value = settings.textSize,
                    onValueChange = { onChange(settings.copy(textSize = it)) },
                    valueRange = 14f..28f,
                    steps = 13,
                    colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onChange(settings.copy(textSize = (settings.textSize - 2f).coerceAtLeast(14f)))
                    }) { Text("کوچک‌تر", fontFamily = Vazir) }
                    OutlinedButton(onClick = {
                        onChange(settings.copy(textSize = (settings.textSize + 2f).coerceAtMost(28f)))
                    }) { Text("بزرگ‌تر", fontFamily = Vazir) }
                }

                Spacer(Modifier.height(18.dp))
                Text("رنگ متن", fontFamily = Vazir, fontWeight = FontWeight.Bold, color = TextMain)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    textColors.forEach { (label, color) ->
                        ColorChoice(label, color, settings.textColor == color) {
                            onChange(settings.copy(textColor = color))
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("رنگ پس‌زمینه", fontFamily = Vazir, fontWeight = FontWeight.Bold, color = TextMain)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    backgroundColors.forEach { (label, color) ->
                        ColorChoice(label, color, settings.backgroundColor == color) {
                            onChange(settings.copy(backgroundColor = color))
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("بستن", fontFamily = Vazir, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun ColorChoice(label: String, color: Int, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(38.dp).clip(CircleShape)
                .background(Color(color))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) Accent else Color.White.copy(alpha = 0.35f),
                    shape = CircleShape
                )
                .clickable { onClick() }
        )
        Spacer(Modifier.height(4.dp))
        Text(label, fontFamily = Vazir, color = TextMuted, fontSize = 11.sp)
    }
}
