package com.example.ui.social

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ImageCompressionUtil
import com.example.data.MatchVideo
import com.example.data.MediaUrlValidator
import com.example.data.Story
import com.example.data.StoryView
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.HairlineDivider
import com.example.ui.components.PlayerAvatarImage
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.players.CloudPhotoTile
import com.example.ui.players.FullScreenVideoPlayerModal
import com.example.ui.theme.CricSquadMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun CreatePostDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (postType: String, caption: String, mediaUrl: String, photoBase64: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var postType by remember { mutableStateOf("text") }
    var caption by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                val b64 = ImageCompressionUtil.compressUriToBase64(context, uri, maxDimensionPx = 720, maxBytes = 120_000)
                if (b64 != null) {
                    photoBase64 = b64
                    localError = null
                } else {
                    localError = "Unable to process selected image."
                }
                compressing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Create Post", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleSelectChipGroup(listOf("Text", "Photo", "Video"), postType.replaceFirstChar { it.uppercase() }) {
                    postType = it.lowercase()
                    localError = null
                }
                if (localError != null) {
                    Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (postType == "photo") {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !compressing,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("create_post_pick_photo")
                    ) {
                        if (compressing) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoBase64 == null) "Upload Cricket Photo" else "Photo Ready • Change")
                    }
                    if (photoBase64 != null) {
                        Base64PhotoBox(
                            base64 = photoBase64,
                            contentDescription = "Selected photo",
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        )
                    }
                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it; localError = null },
                        label = { Text("Or Paste Image Link (https://...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (postType == "video") {
                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it; localError = null },
                        label = { Text("Video URL (MP4 / Cloudinary / YouTube) *") },
                        placeholder = { Text("https://.../highlight.mp4") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_post_video_url")
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(1500); localError = null },
                    label = { Text(if (postType == "text") "Write your cricket update *" else "Caption (Optional)") },
                    minLines = 3,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("create_post_caption_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = mediaUrl.trim()
                    when {
                        postType == "text" && caption.trim().isEmpty() ->
                            localError = "Write something to publish."
                        postType == "photo" && photoBase64 == null && !MediaUrlValidator.isValidHttpUrl(cleanUrl) ->
                            localError = "Upload a photo or enter a valid https:// image link."
                        postType == "video" && !MediaUrlValidator.isValidHttpUrl(cleanUrl) ->
                            localError = "Enter a valid https:// video link."
                        else -> onPublish(postType, caption, cleanUrl, if (postType == "photo") photoBase64 else null)
                    }
                },
                enabled = !isBusy && !compressing,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier.testTag("create_post_publish_btn")
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CreateStoryDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (storyType: String, textContent: String, caption: String, mediaUrl: String, photoBase64: String?, backgroundTone: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var storyType by remember { mutableStateOf("text") }
    var textContent by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var backgroundTone by remember { mutableStateOf("emerald") }
    var compressing by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                val b64 = ImageCompressionUtil.compressUriToBase64(context, uri, maxDimensionPx = 720, maxBytes = 120_000)
                if (b64 != null) {
                    photoBase64 = b64
                    localError = null
                } else {
                    localError = "Unable to process selected photo."
                }
                compressing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = {
            Column {
                Text("Add Status / Story", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Visible to the CricSquad network for 24 hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleSelectChipGroup(listOf("Text", "Photo", "Video"), storyType.replaceFirstChar { it.uppercase() }) {
                    storyType = it.lowercase()
                    localError = null
                }
                if (localError != null) {
                    Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                when (storyType) {
                    "text" -> {
                        OutlinedTextField(
                            value = textContent,
                            onValueChange = { textContent = it.take(400); localError = null },
                            label = { Text("Status Update *") },
                            placeholder = { Text("Ready for Sunday T20 match! Looking for bowlers.") },
                            minLines = 3,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("create_story_text_input")
                        )
                        Text("Background Style", style = MaterialTheme.typography.labelLarge)
                        SingleSelectChipGroup(
                            options = listOf("Emerald", "Charcoal", "Slate", "Sand"),
                            selected = backgroundTone.replaceFirstChar { it.uppercase() }
                        ) { backgroundTone = it.lowercase() }
                    }
                    "photo" -> {
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !compressing,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().testTag("create_story_pick_photo")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoBase64 == null) "Select Photo from Device" else "Photo Selected • Change")
                        }
                        if (photoBase64 != null) {
                            Base64PhotoBox(
                                base64 = photoBase64,
                                contentDescription = "Story photo preview",
                                modifier = Modifier.fillMaxWidth().height(150.dp)
                            )
                        }
                        OutlinedTextField(
                            value = mediaUrl,
                            onValueChange = { mediaUrl = it; localError = null },
                            label = { Text("Or Image URL (https://...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(240) },
                            label = { Text("Short Caption (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        OutlinedTextField(
                            value = mediaUrl,
                            onValueChange = { mediaUrl = it; localError = null },
                            label = { Text("Video URL (MP4 / YouTube) *") },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("create_story_video_url")
                        )
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it.take(240) },
                            label = { Text("Short Caption (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = mediaUrl.trim()
                    when {
                        storyType == "text" && textContent.trim().isEmpty() ->
                            localError = "Enter your status text."
                        storyType == "photo" && photoBase64 == null && !MediaUrlValidator.isValidHttpUrl(cleanUrl) ->
                            localError = "Choose a photo or enter a valid https:// URL."
                        storyType == "video" && !MediaUrlValidator.isValidHttpUrl(cleanUrl) ->
                            localError = "Enter a valid https:// video link."
                        else -> onPublish(storyType, textContent, caption, cleanUrl, if (storyType == "photo") photoBase64 else null, backgroundTone)
                    }
                },
                enabled = !isBusy && !compressing,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier.testTag("create_story_publish_btn")
            ) { Text("Share Status") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun FullScreenStoryViewerDialog(
    group: AuthorStoryGroup,
    currentUserId: String,
    observeViews: (storyId: String) -> Flow<List<StoryView>>,
    onRecordView: (Story) -> Unit,
    onDeleteStory: (String) -> Unit,
    onReportStory: (Story) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (group.stories.isEmpty()) {
        onDismiss()
        return
    }
    var index by remember(group.authorId) { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, group.stories.lastIndex)
    val currentStory = group.stories[safeIndex]
    val isOwner = currentStory.authorId == currentUserId

    var showViewersSheet by remember { mutableStateOf(false) }
    var activeVideo by remember { mutableStateOf<MatchVideo?>(null) }

    LaunchedEffect(currentStory.id) {
        if (!isOwner) {
            onRecordView(currentStory)
        }
    }

    val storyBrush = when (currentStory.backgroundTone) {
        "emerald" -> Brush.verticalGradient(listOf(Color(0xFF0E291E), Color(0xFF06110D)))
        "slate" -> Brush.verticalGradient(listOf(Color(0xFF151C28), Color(0xFF0A0D12)))
        "sand" -> Brush.verticalGradient(listOf(Color(0xFF282012), Color(0xFF120E08)))
        else -> Brush.verticalGradient(listOf(Color(0xFF14161A), Color(0xFF000000)))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Tap left / right zones to navigate stories
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { if (safeIndex > 0) index-- }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable {
                            if (safeIndex < group.stories.lastIndex) index++ else onDismiss()
                        }
                )
            }

            // Content Layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 74.dp, bottom = 74.dp),
                contentAlignment = Alignment.Center
            ) {
                when (currentStory.storyType) {
                    "text" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(storyBrush)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentStory.textContent,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    "photo" -> {
                        if (!currentStory.photoBase64.isNullOrBlank()) {
                            Base64PhotoBox(
                                base64 = currentStory.photoBase64,
                                contentDescription = currentStory.caption.ifBlank { "Story photo" },
                                shape = RoundedCornerShape(0.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (currentStory.mediaUrl.isNotBlank()) {
                            CloudPhotoTile(
                                photoUrl = currentStory.mediaUrl,
                                contentDescription = currentStory.caption.ifBlank { "Story photo" },
                                cornerRadius = 0.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Surface(
                                color = Color(0xFF15181E),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable {
                                        activeVideo = MatchVideo(
                                            url = currentStory.mediaUrl,
                                            title = currentStory.caption.ifBlank { "${group.authorName}'s Status Video" }
                                        )
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircleOutline,
                                        contentDescription = "Play status video",
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Tap to watch video status",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Button(
                                onClick = {
                                    activeVideo = MatchVideo(
                                        url = currentStory.mediaUrl,
                                        title = currentStory.caption.ifBlank { "${group.authorName}'s Status Video" }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Play Video")
                            }
                        }
                    }
                }

                if (currentStory.caption.isNotBlank() && currentStory.storyType != "text") {
                    Surface(
                        color = Color(0xB3000000),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = currentStory.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Top Progress + Author Bar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x88000000))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    group.stories.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i <= safeIndex) Color.White else Color.White.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onDismiss()
                                onOpenAuthorProfile(group.authorId)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerAvatarImage(
                            photoUrl = group.authorPhotoUrl,
                            photoBase64 = group.authorPhotoBase64,
                            contentDescription = group.authorName,
                            fallbackText = group.authorName,
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = group.authorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                if (group.authorVerified) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = formatTimestamp(currentStory.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB8C0CC)
                            )
                        }
                    }

                    if (isOwner) {
                        IconButton(
                            onClick = {
                                val deletingId = currentStory.id
                                if (group.stories.size <= 1) onDismiss()
                                onDeleteStory(deletingId)
                            },
                            modifier = Modifier.testTag("story_delete_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete status", tint = Color.White)
                        }
                    } else {
                        IconButton(onClick = { onReportStory(currentStory) }) {
                            Icon(Icons.Outlined.Flag, contentDescription = "Report status", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close status", tint = Color.White)
                    }
                }
            }

            // Bottom Viewer Count for Owner
            if (isOwner) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color(0x99000000))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0x26FFFFFF),
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                        modifier = Modifier
                            .clickable { showViewersSheet = true }
                            .testTag("story_viewers_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = "Viewers",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${currentStory.viewsCount} view${if (currentStory.viewsCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet && isOwner) {
        val views by observeViews(currentStory.id).collectAsStateWithLifecycle(initialValue = emptyList())
        AlertDialog(
            onDismissRequest = { showViewersSheet = false },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Viewed By (${views.size})", style = MaterialTheme.typography.titleMedium) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (views.isEmpty()) {
                        item {
                            Text(
                                text = "No viewers recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(views, key = { it.id }) { viewer ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PlayerAvatarImage(
                                    photoUrl = null,
                                    photoBase64 = viewer.viewerPhotoBase64,
                                    contentDescription = viewer.viewerName,
                                    fallbackText = viewer.viewerName,
                                    shape = CircleShape,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(viewer.viewerName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = formatTimestamp(viewer.viewedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showViewersSheet = false }) { Text("Close") }
            }
        )
    }

    activeVideo?.let { video ->
        FullScreenVideoPlayerModal(
            video = video,
            playerName = group.authorName,
            onDismiss = { activeVideo = null }
        )
    }
}
