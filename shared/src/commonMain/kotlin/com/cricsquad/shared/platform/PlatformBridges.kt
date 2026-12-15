package com.cricsquad.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.gitlive.firebase.firestore.Timestamp

object PlatformLog {
    fun d(tag: String, message: String) = platformLogD(tag, message)
    fun e(tag: String, message: String, throwable: Throwable? = null) = platformLogE(tag, message, throwable)
}

expect fun platformLogD(tag: String, message: String)
expect fun platformLogE(tag: String, message: String, throwable: Throwable?)

expect fun currentEpochMillis(): Long
expect fun formatEpochMillis(epochMillis: Long): String

fun formatTimestamp(timestamp: Timestamp?): String {
    val millis = if (timestamp != null) {
        timestamp.seconds * 1000L + timestamp.nanoseconds / 1_000_000L
    } else {
        currentEpochMillis()
    }
    return formatEpochMillis(millis)
}

fun formatInr(amount: Int): String {
    val negative = amount < 0
    val absStr = kotlin.math.abs(amount).toString()
    val formatted = if (absStr.length <= 3) {
        absStr
    } else {
        val lastThree = absStr.takeLast(3)
        val rest = absStr.dropLast(3)
        val grouped = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            grouped.append(rest[i])
            count++
            if (count == 2 && i > 0) {
                grouped.append(',')
                count = 0
            }
        }
        grouped.reverse().append(',').append(lastThree).toString()
    }
    return if (negative) "-₹$formatted" else "₹$formatted"
}

fun formatVideoTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val secStr = if (secs < 10) "0$secs" else secs.toString()
    return "$mins:$secStr"
}

expect fun createPreferencesDataStore(): DataStore<Preferences>

@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

interface PlatformActions {
    fun openWhatsApp(digits: String, message: String? = null)
    fun dialPhone(phoneDigits: String)
    fun openExternalUrl(url: String)
    fun shareText(subject: String, text: String)
    fun copyToClipboard(label: String, text: String)
}

@Composable
expect fun rememberPlatformActions(): PlatformActions

expect fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap?

@Composable
expect fun rememberPhotoPicker(
    maxDimensionPx: Int = 360,
    maxBytes: Int = 38_000,
    onPickedBase64: (String?) -> Unit
): () -> Unit

expect fun resolveDefaultWebClientId(): String

@Composable
expect fun rememberGoogleSignInLauncher(
    webClientId: String,
    onResult: (idToken: String?, accessToken: String?, errorMessage: String?) -> Unit
): () -> Unit

expect suspend fun platformSignOut()

interface VideoPlaybackControl {
    fun play()
    fun pause()
    fun seekTo(ms: Int)
    fun setMuted(muted: Boolean)
    fun stop()
}

@Composable
expect fun PlatformDirectVideoPlayer(
    url: String,
    retryKey: Int,
    isMuted: Boolean,
    modifier: Modifier,
    onPrepared: (durationMs: Int, control: VideoPlaybackControl) -> Unit,
    onProgress: (posMs: Int, durationMs: Int, isPlaying: Boolean) -> Unit,
    onError: () -> Unit
)

@Composable
expect fun PlatformYouTubePlayer(
    youtubeId: String,
    modifier: Modifier,
    onLoaded: () -> Unit
)
