package com.cricsquad.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.viewinterop.UIKitView
import androidx.compose.ui.viewinterop.UIKitViewController
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.cricsquad.shared.data.MediaUrlValidator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import kotlinx.coroutines.delay
import okio.Path.Companion.toPath
import org.jetbrains.skia.Image
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerStatusFailed
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.muted
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.status
import platform.AVKit.AVPlayerViewController
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSizeMake
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.CoreMedia.kCMTimeZero
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSLog
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.WebKit.WKAudiovisualMediaTypeNone
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

object IosBridgeRegistry {
    var googleSignInHandler: (((idToken: String?, accessToken: String?, error: String?) -> Unit) -> Unit)? = null
    var googleSignOutHandler: (() -> Unit)? = null
}

actual fun platformLogD(tag: String, message: String) {
    NSLog("[%@] %@", tag, message)
}

actual fun platformLogE(tag: String, message: String, throwable: Throwable?) {
    NSLog("[ERROR %@] %@ %@", tag, message, throwable?.message ?: "")
}

actual fun currentEpochMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun formatEpochMillis(epochMillis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)
    val formatter = NSDateFormatter().apply {
        dateFormat = "dd MMM yyyy, hh:mm a"
        locale = NSLocale.currentLocale
    }
    return formatter.stringFromDate(date)
}

private var iosDataStoreInstance: DataStore<Preferences>? = null

@OptIn(ExperimentalForeignApi::class)
actual fun createPreferencesDataStore(): DataStore<Preferences> {
    iosDataStoreInstance?.let { return it }
    val docUrl = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    val dirPath = docUrl?.path ?: "/tmp"
    val fullPath = "$dirPath/cricsquad_prefs.preferences_pb".toPath()
    return PreferenceDataStoreFactory.createWithPath(produceFile = { fullPath }).also {
        iosDataStoreInstance = it
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS uses visible TopAppBar back navigation and modal close controls.
}

private fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val windowScene = scenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val keyWindow = windowScene?.windows?.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
        ?: UIApplication.sharedApplication.keyWindow
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}

@Composable
actual fun rememberPlatformActions(): PlatformActions {
    return remember {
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
                openExternalUrl("tel://$clean")
            }

            override fun openExternalUrl(url: String) {
                val nsUrl = NSURL.URLWithString(url) ?: return
                UIApplication.sharedApplication.openURL(
                    url = nsUrl,
                    options = emptyMap<Any?, Any?>(),
                    completionHandler = null
                )
            }

            override fun shareText(subject: String, text: String) {
                val vc = findTopViewController() ?: return
                val activityVc = UIActivityViewController(
                    activityItems = listOf(text),
                    applicationActivities = null
                )
                vc.presentViewController(activityVc, animated = true, completion = null)
            }

            override fun copyToClipboard(label: String, text: String) {
                UIPasteboard.generalPasteboard.string = text
            }
        }
    }
}

@OptIn(ExperimentalEncodingApi::class)
actual fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val cleaned = base64.replace("\n", "").replace("\r", "").trim()
        val bytes = Base64.decode(cleaned)
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

private var activePickerDelegate: NSObject? = null

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberPhotoPicker(
    maxDimensionPx: Int,
    maxBytes: Int,
    onPickedBase64: (String?) -> Unit
): () -> Unit {
    val callbackState by rememberUpdatedState(onPickedBase64)

    return remember(maxDimensionPx, maxBytes) {
        {
            val presenter = findTopViewController()
            if (presenter == null) {
                callbackState(null)
            } else {
                val config = PHPickerConfiguration().apply {
                    selectionLimit = 1
                    filter = PHPickerFilter.imagesFilter
                }
                val picker = PHPickerViewController(configuration = config)
                val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                        picker.dismissViewControllerAnimated(true, completion = null)
                        activePickerDelegate = null
                        val result = didFinishPicking.firstOrNull() as? PHPickerResult
                        val provider = result?.itemProvider
                        if (provider == null) {
                            callbackState(null)
                            return
                        }
                        provider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
                            val encoded = data?.let { rawData ->
                                val uiImage = UIImage(data = rawData)
                                compressIosUiImageToBase64(uiImage, maxDimensionPx, maxBytes)
                            }
                            dispatch_async(dispatch_get_main_queue()) {
                                callbackState(encoded)
                            }
                        }
                    }
                }
                activePickerDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun compressIosUiImageToBase64(
    image: UIImage,
    maxDimensionPx: Int,
    maxBytes: Int
): String? {
    val sizeTuple = image.size
    var targetW = 0.0
    var targetH = 0.0
    sizeTuple.useContents {
        val maxSide = maxOf(width, height).coerceAtLeast(1.0)
        val scale = (maxDimensionPx.toDouble() / maxSide).coerceAtMost(1.0)
        targetW = (width * scale).coerceAtLeast(1.0)
        targetH = (height * scale).coerceAtLeast(1.0)
    }

    UIGraphicsBeginImageContextWithOptions(CGSizeMake(targetW, targetH), false, 1.0)
    image.drawInRect(CGRectMake(0.0, 0.0, targetW, targetH))
    val resized = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    val finalImg = resized ?: image

    var quality = 0.82
    var bestData = UIImageJPEGRepresentation(finalImg, quality)
    while (bestData != null && bestData.length.toInt() > maxBytes && quality >= 0.34) {
        quality -= 0.12
        bestData = UIImageJPEGRepresentation(finalImg, quality)
    }
    return bestData?.base64EncodedStringWithOptions(0u)
}

actual fun resolveDefaultWebClientId(): String = ""

@Composable
actual fun rememberGoogleSignInLauncher(
    webClientId: String,
    onResult: (idToken: String?, accessToken: String?, errorMessage: String?) -> Unit
): () -> Unit {
    val callbackState by rememberUpdatedState(onResult)
    return remember {
        {
            val handler = IosBridgeRegistry.googleSignInHandler
            if (handler == null) {
                callbackState(
                    null,
                    null,
                    "Google Sign-In bridge is not configured on iOS yet. Add GoogleService-Info.plist and sign in with Email & Password below."
                )
            } else {
                handler.invoke { idToken, accessToken, error ->
                    callbackState(idToken, accessToken, error)
                }
            }
        }
    }
}

actual suspend fun platformSignOut() {
    runCatching { IosBridgeRegistry.googleSignOutHandler?.invoke() }
    runCatching { Firebase.auth.signOut() }
}

@OptIn(ExperimentalForeignApi::class)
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
    val onPreparedState by rememberUpdatedState(onPrepared)
    val onProgressState by rememberUpdatedState(onProgress)
    val onErrorState by rememberUpdatedState(onError)

    val avPlayer = remember(url, retryKey) {
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl != null) AVPlayer(uRL = nsUrl) else AVPlayer()
    }

    var preparedNotified by remember(url, retryKey) { mutableStateOf(false) }

    LaunchedEffect(isMuted, avPlayer) {
        avPlayer.muted = isMuted
    }

    DisposableEffect(avPlayer) {
        val endObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = avPlayer.currentItem,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            avPlayer.seekToTime(kCMTimeZero.readValue())
            avPlayer.play()
        }
        avPlayer.play()
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(endObserver)
            avPlayer.pause()
            avPlayer.replaceCurrentItemWithPlayerItem(null)
        }
    }

    LaunchedEffect(avPlayer, url, retryKey) {
        while (true) {
            val item = avPlayer.currentItem
            if (avPlayer.status == AVPlayerStatusFailed || item?.status == AVPlayerItemStatusFailed) {
                onErrorState()
                break
            }
            val posSec = CMTimeGetSeconds(avPlayer.currentTime())
            val durSec = item?.let { CMTimeGetSeconds(it.duration) } ?: 0.0
            val posMs = if (posSec.isFinite() && posSec >= 0.0) (posSec * 1000.0).toInt() else 0
            val durMs = if (durSec.isFinite() && durSec > 0.0) (durSec * 1000.0).toInt() else 0
            val playing = avPlayer.rate > 0f

            if (!preparedNotified && (durMs > 0 || playing)) {
                preparedNotified = true
                val control = object : VideoPlaybackControl {
                    override fun play() { avPlayer.play() }
                    override fun pause() { avPlayer.pause() }
                    override fun seekTo(ms: Int) {
                        avPlayer.seekToTime(CMTimeMakeWithSeconds(ms / 1000.0, 600))
                    }
                    override fun setMuted(muted: Boolean) { avPlayer.muted = muted }
                    override fun stop() {
                        avPlayer.pause()
                        avPlayer.replaceCurrentItemWithPlayerItem(null)
                    }
                }
                onPreparedState(durMs, control)
            }
            if (preparedNotified) {
                onProgressState(posMs, durMs, playing)
            }
            delay(400L)
        }
    }

    UIKitViewController(
        factory = {
            AVPlayerViewController().apply {
                player = avPlayer
                showsPlaybackControls = false
                view.backgroundColor = UIColor.blackColor
            }
        },
        modifier = modifier
    )
}

private var activeWebNavDelegate: NSObject? = null

@OptIn(ExperimentalForeignApi::class)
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
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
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

    UIKitView(
        factory = {
            val config = WKWebViewConfiguration().apply {
                allowsInlineMediaPlayback = true
                mediaTypesRequiringUserActionForPlayback = WKAudiovisualMediaTypeNone
            }
            val webView = WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                backgroundColor = UIColor.blackColor
                opaque = false
            }
            val navDelegate = object : NSObject(), WKNavigationDelegateProtocol {
                override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
                    onLoadedState()
                }

                override fun webView(
                    webView: WKWebView,
                    decidePolicyForNavigationAction: WKNavigationAction,
                    decisionHandler: (WKNavigationActionPolicy) -> Unit
                ) {
                    val host = decidePolicyForNavigationAction.request.URL?.host?.lowercase().orEmpty()
                    val allowed = host.isEmpty() ||
                        host.endsWith("cricsquad.app") ||
                        host.endsWith("youtube.com") ||
                        host.endsWith("youtu.be") ||
                        host.endsWith("youtube-nocookie.com")
                    decisionHandler(
                        if (allowed) WKNavigationActionPolicy.WKNavigationActionPolicyAllow
                        else WKNavigationActionPolicy.WKNavigationActionPolicyCancel
                    )
                }
            }
            activeWebNavDelegate = navDelegate
            webView.navigationDelegate = navDelegate
            webView.loadHTMLString(
                string = embedHtml,
                baseURL = NSURL.URLWithString("https://cricsquad.app")
            )
            webView
        },
        modifier = modifier
    )
}
