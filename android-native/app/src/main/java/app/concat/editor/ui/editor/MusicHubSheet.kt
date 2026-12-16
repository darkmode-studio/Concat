// SPDX-License-Identifier: AGPL-3.0-or-later

package app.concat.editor.ui.editor

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

private const val CATALOG_URL =
    "https://raw.githubusercontent.com/darkmode-studio/Concat/main/assets/audio_catalog.json"

private data class AudioTrackItem(
    val id: String,
    val title: String,
    val category: String,
    val durationSec: Int,
    val bpm: Int?,
    val license: String,
    val url: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicHubSheet(
    model: EditorViewModel,
    onImportLocal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui by model.ui.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf("All") }
    var loadingCatalog by remember { mutableStateOf(true) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<AudioTrackItem>>(emptyList()) }
    var playingId by remember { mutableStateOf<String?>(null) }
    val player = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }

    LaunchedEffect(Unit) {
        loadingCatalog = true
        tracks = fetchAudioCatalog(context)
        loadingCatalog = false
    }

    val pickVideoForAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busyMessage = "Extracting audio from video..."
                errorMessage = null
                val result = extractAudioFromVideo(context, uri)
                busyMessage = null
                result.onSuccess { outFile ->
                    model.placeSound(outFile.absolutePath, ui.playhead, "Extracted Audio")
                    onDismiss()
                }.onFailure { err ->
                    errorMessage = err.message ?: "Could not extract audio from this video."
                }
            }
        }
    }

    val categories = listOf("All", "Reels Beats", "Lo-Fi", "Cinematic", "SFX")
    val filtered = if (selectedCategory == "All") {
        tracks
    } else {
        tracks.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Music & Sound Effects",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { pickVideoForAudio.launch(arrayOf("video/*")) },
                    enabled = busyMessage == null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Extract from Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onImportLocal()
                    },
                    enabled = busyMessage == null,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Local Audio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (busyMessage != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.padding(2.dp))
                    Text(busyMessage!!, fontSize = 13.sp)
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFFF6B6B),
                    fontSize = 13.sp,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }

            when {
                loadingCatalog -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x18FFFFFF))
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "No tracks in this category yet. Use Extract from Video to pull audio from any saved Reel, or add royalty-free tracks to assets/audio_catalog.json.",
                            fontSize = 13.sp,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x14FFFFFF))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildString {
                                        append(item.category)
                                        append(" • ${item.durationSec}s")
                                        if (item.bpm != null) append(" • ${item.bpm} BPM")
                                    }
                                    Text(
                                        text = meta,
                                        fontSize = 12.sp,
                                        color = Color(0xAAFFFFFF),
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            if (playingId == item.id) {
                                                runCatching { if (player.isPlaying) player.stop() }
                                                playingId = null
                                            } else {
                                                busyMessage = "Loading preview..."
                                                val file = downloadCatalogAudio(context, item)
                                                busyMessage = null
                                                file.onSuccess { audioFile ->
                                                    runCatching {
                                                        player.reset()
                                                        player.setDataSource(audioFile.absolutePath)
                                                        player.prepare()
                                                        player.setOnCompletionListener { playingId = null }
                                                        player.start()
                                                        playingId = item.id
                                                    }.onFailure {
                                                        errorMessage = "Preview failed."
                                                    }
                                                }.onFailure {
                                                    errorMessage = it.message ?: "Download failed."
                                                }
                                            }
                                        }
                                    },
                                ) {
                                    Text(if (playingId == item.id) "Stop" else "Play")
                                }

                                Button(
                                    onClick = {
                                        scope.launch {
                                            busyMessage = "Adding ${item.title}..."
                                            val file = downloadCatalogAudio(context, item)
                                            busyMessage = null
                                            file.onSuccess { audioFile ->
                                                model.placeSound(audioFile.absolutePath, ui.playhead, item.title)
                                                onDismiss()
                                            }.onFailure {
                                                errorMessage = it.message ?: "Download failed."
                                            }
                                        }
                                    },
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private suspend fun fetchAudioCatalog(context: Context): List<AudioTrackItem> = withContext(Dispatchers.IO) {
    val raw = runCatching {
        val conn = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }
        conn.inputStream.bufferedReader().use { it.readText() }
    }.getOrNull() ?: return@withContext emptyList()

    runCatching {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("items") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    AudioTrackItem(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        category = obj.optString("category", "Reels Beats"),
                        durationSec = obj.optInt("durationSec", 15),
                        bpm = if (obj.has("bpm") && !obj.isNull("bpm")) obj.getInt("bpm") else null,
                        license = obj.optString("license", "CC0"),
                        url = obj.getString("url"),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private suspend fun downloadCatalogAudio(context: Context, item: AudioTrackItem): Result<File> =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "music_hub").apply { mkdirs() }
            val ext = item.url.substringAfterLast('.', "m4a").takeWhile { it.isLetterOrDigit() }.ifEmpty { "m4a" }
            val out = File(dir, "${item.id}.$ext")
            if (out.exists() && out.length() > 0L) return@runCatching out
            val conn = (URL(item.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
            }
            conn.inputStream.use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            }
            out
        }
    }

private suspend fun extractAudioFromVideo(context: Context, uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.filesDir, "extracted_audio").apply { mkdirs() }
            val outFile = File(outDir, "reel_audio_${System.currentTimeMillis()}.m4a")
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = format
                        break
                    }
                }
                if (audioTrackIndex < 0 || audioFormat == null) {
                    error("No audio track found in selected video.")
                }
                extractor.selectTrack(audioTrackIndex)
                val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                try {
                    val muxerTrack = muxer.addTrack(audioFormat)
                    muxer.start()
                    val maxSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
                    } else {
                        256 * 1024
                    }
                    val buffer = ByteBuffer.allocate(maxSize)
                    val info = MediaCodec.BufferInfo()
                    while (true) {
                        info.offset = 0
                        info.size = extractor.readSampleData(buffer, 0)
                        if (info.size < 0) {
                            info.size = 0
                            break
                        }
                        info.presentationTimeUs = extractor.sampleTime
                        info.flags = extractor.sampleFlags
                        muxer.writeSampleData(muxerTrack, buffer, info)
                        extractor.advance()
                    }
                    muxer.stop()
                } finally {
                    muxer.release()
                }
            } finally {
                extractor.release()
            }
            outFile
        }
    }
