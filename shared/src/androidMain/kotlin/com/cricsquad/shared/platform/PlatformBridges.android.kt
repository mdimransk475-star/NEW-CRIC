package com.cricsquad.shared.platform

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cricsquad.shared.data.MediaUrlValidator
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AndroidPlatformContext {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun requireContext(): Context =
        checkNotNull(appContext) { "AndroidPlatformContext.init(context) must be called before using shared module." }
}

actual fun platformLogD(tag: String, message: String) {
    Log.d(tag, message)
}

actual fun platformLogE(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
}

actual fun currentEpochMillis(): Long = System.currentTimeMillis()

actual fun formatEpochMillis(epochMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return fmt.format(Date(epochMillis))
}

private var androidDataStoreInstance: DataStore<Preferences>? = null

actual fun createPreferencesDataStore(): DataStore<Preferences> {
    androidDataStoreInstance?.let { return it }
    val ctx = AndroidPlatformContext.requireContext()
    val path = ctx.filesDir.resolve("cricsquad_prefs.preferences_pb").absolutePath.toPath()
    return PreferenceDataStoreFactory.createWithPath(produceFile = { path }).also {
        androidDataStoreInstance = it
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberPlatformActions(): PlatformActions {
    val context = LocalContext.current
    return remember(context) {
        object : PlatformActions {
            override fun openWhatsApp(digits: String, message: String?) {
                val clean = digits.filter { it.isDigit() }
                if (clean.length < 10) return
                val url = if (!message.isNullOrBlank()) {
                    "https://wa.me/$clean?text=${MediaUrlValidator.urlEncodeComponent(message)}"
                } else {
                    "https://wa.me/$clean"
                }
                openExternalUrl(url)
            }

            override fun dialPhone(phoneDigits: String) {
                val clean = phoneDigits.filter { it.isDigit() }
                if (clean.length < 10) return
                runCatching {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }

            override fun openExternalUrl(url: String) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            }

            override fun shareText(subject: String, text: String) {
                runCatching {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, subject)
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    val chooser = Intent.createChooser(intent, subject)
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }
            }

            override fun copyToClipboard(label: String, text: String) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, text))
            }
        }
    }
}

actual fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
actual fun rememberPhotoPicker(
    maxDimensionPx: Int,
    maxBytes: Int,
    onPickedBase64: (String?) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val callbackState by rememberUpdatedState(onPickedBase64)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            callbackState(null)
        } else {
            scope.launch {
                val encoded = compressAndroidUriToBase64(context, uri, maxDimensionPx, maxBytes)
                callbackState(encoded)
            }
        }
    }

    return remember(launcher) {
        {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}

private suspend fun compressAndroidUriToBase64(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int,
    maxBytes: Int
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@withContext null

        var sampleSize = 1
        while (origW / sampleSize > maxDimensionPx * 2 || origH / sampleSize > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val maxSide = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
        val scale = (maxDimensionPx.toFloat() / maxSide).coerceAtMost(1f)
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        var quality = 82
        val baos = ByteArrayOutputStream()
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            quality -= 12
        } while (baos.size() > maxBytes && quality >= 34)

        scaled.recycle()
        Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

actual fun resolveDefaultWebClientId(): String {
    val ctx = AndroidPlatformContext.requireContext()
    val resId = ctx.resources.getIdentifier("default_web_client_id", "string", ctx.packageName)
    return if (resId != 0) ctx.getString(resId) else ""
}

@Composable
actual fun rememberGoogleSignInLauncher(
    webClientId: String,
    onResult: (idToken: String?, accessToken: String?, errorMessage: String?) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val callbackState by rememberUpdatedState(onResult)

    return remember(context, webClientId) {
        {
            if (webClientId.isBlank()) {
                callbackState(
                    null,
                    null,
                    "Google Sign-In requires OAuth configuration (default_web_client_id). Use Email & Password below or verify google-services.json."
                )
            } else {
                scope.launch {
                    try {
                        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(signInWithGoogleOption)
                            .build()
                        val result = credentialManager.getCredential(context = context, request = request)
                        val cred = result.credential
                        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                            callbackState(googleCred.idToken, null, null)
                        } else {
                            callbackState(null, null, "Unexpected credential type returned.")
                        }
                    } catch (e: GetCredentialCancellationException) {
                        callbackState(null, null, "Google Sign-In cancelled.")
                    } catch (e: NoCredentialException) {
                        try {
                            val googleIdOption = GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId(webClientId)
                                .build()
                            val fallbackReq = GetCredentialRequest.Builder()
                                .addCredentialOption(googleIdOption)
                                .build()
                            val res = credentialManager.getCredential(context = context, request = fallbackReq)
                            val cred = res.credential
                            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                                callbackState(googleCred.idToken, null, null)
                            } else {
                                callbackState(null, null, "No Google account available on device.")
                            }
                        } catch (inner: Exception) {
                            callbackState(
                                null,
                                null,
                                inner.localizedMessage ?: "No Google account found on device. Use Email Sign-In below."
                            )
                        }
                    } catch (e: Exception) {
                        callbackState(null, null, e.localizedMessage ?: "Google Sign-In failed.")
                    }
                }
            }
        }
    }
}

actual suspend fun platformSignOut() {
    runCatching { Firebase.auth.signOut() }
    runCatching {
        val ctx = AndroidPlatformContext.requireContext()
        CredentialManager.create(ctx).clearCredentialState(ClearCredentialStateRequest())
    }
}

@Composable
actual fun PlatformDirectVideoPlayer(
    url: String,
    retryKey: Int,
    isMuted: Boolean,
    modifier: Modifier,
    onPrepared: (durationMs: Int, control: VideoPlaybackControl) -> Unit,
    onProgress: (posMs: Int, durationMs: Int, isPlaying: Boolean) -> Unit,
    onError: () -> Unit
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    val onPreparedState by rememberUpdatedState(onPrepared)
    val onProgressState by rememberUpdatedState(onProgress)
    val onErrorState by rememberUpdatedState(onError)

    LaunchedEffect(isMuted) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    LaunchedEffect(url, retryKey) {
        while (true) {
            val vv = videoViewRef
            if (vv != null) {
                val playing = runCatching { vv.isPlaying }.getOrDefault(false)
                val pos = runCatching { vv.currentPosition }.getOrDefault(0)
                val dur = runCatching { vv.duration }.getOrDefault(0)
                onProgressState(pos, dur, playing)
            }
            delay(400L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setVideoURI(Uri.parse(url))
                setOnPreparedListener { mp ->
                    mediaPlayerRef = mp
                    mp.isLooping = true
                    val vol = if (isMuted) 0f else 1f
                    mp.setVolume(vol, vol)
                    val dur = mp.duration.coerceAtLeast(0)
                    start()
                    val control = object : VideoPlaybackControl {
                        override fun play() { start() }
                        override fun pause() { pause() }
                        override fun seekTo(ms: Int) { seekTo(ms) }
                        override fun setMuted(muted: Boolean) {
                            val v = if (muted) 0f else 1f
                            runCatching { mediaPlayerRef?.setVolume(v, v) }
                        }
                        override fun stop() { stopPlayback() }
                    }
                    onPreparedState(dur, control)
                }
                setOnErrorListener { _, _, _ ->
                    onErrorState()
                    true
                }
                videoViewRef = this
            }
        },
        update = { vv ->
            if (vv.tag != retryKey) {
                vv.tag = retryKey
                vv.setVideoURI(Uri.parse(url))
            }
        },
        modifier = modifier
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun PlatformYouTubePlayer(
    youtubeId: String,
    modifier: Modifier,
    onLoaded: () -> Unit
) {
    val onLoadedState by rememberUpdatedState(onLoaded)
    val embedHtml = remember(youtubeId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            iframe { width: 100%; height: 100%; border: 0; }
          </style>
        </head>
        <body>
          <iframe
            src="https://www.youtube.com/embed/$youtubeId?autoplay=1&playsinline=1&rel=0&modestbranding=1"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen"
            allowfullscreen>
          </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadedState()
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val host = request?.url?.host?.lowercase().orEmpty()
                        val isAllowed = host.endsWith("youtube.com") ||
                            host.endsWith("youtu.be") ||
                            host.endsWith("youtube-nocookie.com")
                        return !isAllowed
                    }
                }
                loadDataWithBaseURL(
                    "https://cricsquad.app",
                    embedHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        modifier = modifier
    )
}
