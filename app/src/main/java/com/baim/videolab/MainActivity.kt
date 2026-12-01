package com.baim.videolab

import android.net.Uri
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Effects
import androidx.media3.effect.Presentation
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.VideoEncoderSettings
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.io.File

private val Background = Color(0xFF080A13)
private val SurfaceDark = Color(0xFF151827)
private val Purple = Color(0xFF9B83FF)
private val Cyan = Color(0xFF4DE1D2)
private val Muted = Color(0xFF9BA3B7)

class MainActivity : ComponentActivity() {

    private var transformer: Transformer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var selectedVideo by remember { mutableStateOf<Uri?>(null) }
            var targetFps by remember { mutableIntStateOf(60) }
            var resolutionHeight by remember { mutableIntStateOf(0) }
            var targetBitrate by remember { mutableIntStateOf(8_000_000) }
            var exportProgress by remember { mutableIntStateOf(0) }
            var busy by remember { mutableStateOf(false) }
            var status by remember { mutableStateOf("Siap memproses video") }
            var outputPath by remember { mutableStateOf<String?>(null) }
            var exportedFile by remember { mutableStateOf<File?>(null) }
            var savedUri by remember { mutableStateOf<Uri?>(null) }

            val picker = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                selectedVideo = uri
                outputPath = null
                status = if (uri != null) {
                    "Video berhasil dipilih"
                } else {
                    "Belum ada video dipilih"
                }
            }

            val saveLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("video/mp4")
            ) { destination ->
                val source = exportedFile
                if (destination != null && source != null) {
                    try {
                        contentResolver.openOutputStream(destination)?.use { output ->
                            source.inputStream().use { input ->
                                input.copyTo(output)
                            }
                        } ?: error("Tidak bisa membuka lokasi penyimpanan")

                        savedUri = destination
                        Toast.makeText(
                            this@MainActivity,
                            "Video berhasil disimpan",
                            Toast.LENGTH_LONG
                        ).show()
                    } catch (e: Exception) {
                        status = "Gagal menyimpan: ${e.message}"
                    }
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Purple,
                    secondary = Cyan,
                    background = Background,
                    surface = SurfaceDark
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Background)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {

                    // HEADER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "BAIM VIDEO LAB",
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                "VIDEO PROCESSING STUDIO",
                                color = Muted,
                                fontSize = 10.sp,
                                letterSpacing = 2.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Purple, Cyan)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "BV",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp
                            )
                        }
                    }

                    // HERO
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF29204D),
                                            Color(0xFF172B3B),
                                            Color(0xFF151827)
                                        )
                                    )
                                )
                                .padding(22.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "YOUR MEDIA,\nBETTER QUALITY.",
                                    color = Color.White,
                                    fontSize = 27.sp,
                                    lineHeight = 33.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Optimalkan video untuk dibagikan ke WhatsApp Status.",
                                    color = Color(0xFFD0D2E1),
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Tag("HD EXPORT")
                                    Tag("FPS CONTROL")
                                }
                            }
                        }
                    }

                    // MEDIA PICKER
                    SectionTitle("01", "PILIH MEDIA")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                if (selectedVideo == null)
                                    "Belum ada video dipilih"
                                else
                                    "Video siap diproses",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                if (selectedVideo == null)
                                    "Pilih video dari galeri perangkat."
                                else
                                    selectedVideo.toString(),
                                color = Muted,
                                fontSize = 11.sp,
                                maxLines = 2
                            )

                            Button(
                                onClick = { picker.launch("video/*") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF302853)
                                )
                            ) {
                                Text("＋   PILIH VIDEO")
                            }
                        }
                    }

                    // FPS
                    SectionTitle("02", "FRAME RATE")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Output FPS",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "$targetFps FPS",
                                    color = Cyan,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                listOf(30, 60, 90, 120).forEach { fps ->
                                    FilterChip(
                                        selected = targetFps == fps,
                                        onClick = { targetFps = fps },
                                        label = {
                                            Text("$fps")
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Purple,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Text(
                                "FPS output dibatasi sesuai pilihan. FPS lebih tinggi dari sumber tidak otomatis menghasilkan detail gerakan baru.",
                                color = Muted,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    // RESOLUTION
                    SectionTitle("03", "OUTPUT RESOLUTION")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Resolusi video",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(
                                    rememberScrollState()
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to "Original",
                                    720 to "720p",
                                    1080 to "1080p"
                                ).forEach { option ->
                                    FilterChip(
                                        selected = resolutionHeight == option.first,
                                        onClick = {
                                            resolutionHeight = option.first
                                        },
                                        label = { Text(option.second) }
                                    )
                                }
                            }
                            Text(
                                "Original mempertahankan ukuran sumber. Resolusi lebih tinggi tidak menambah detail asli.",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // BITRATE
                    SectionTitle("04", "ENCODING QUALITY")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Target video bitrate",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(
                                    rememberScrollState()
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    4_000_000 to "4 Mbps",
                                    8_000_000 to "8 Mbps",
                                    12_000_000 to "12 Mbps"
                                ).forEach { option ->
                                    FilterChip(
                                        selected = targetBitrate == option.first,
                                        onClick = {
                                            targetBitrate = option.first
                                        },
                                        label = { Text(option.second) }
                                    )
                                }
                            }
                            Text(
                                "Bitrate lebih tinggi dapat menghasilkan file lebih besar. Encoder perangkat dapat menyesuaikan atau mengabaikan permintaan ini.",
                                color = Muted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // PROCESS
                    SectionTitle("03", "PROCESSING")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = SurfaceDark
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                status,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (busy) {
                                Text(
                                    "$exportProgress%",
                                    color = Cyan,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = exportProgress / 100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = Cyan,
                                    trackColor = Color(0xFF303548)
                                )
                                Text(
                                    "Progres ekspor Media3",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                                OutlinedButton(
                                    onClick = {
                                        transformer?.cancel()
                                        busy = false
                                        exportProgress = 0
                                        status = "Ekspor dibatalkan"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("BATALKAN EKSPOR")
                                }
                            }

                            Button(
                                onClick = {
                                    val uri = selectedVideo ?: return@Button

                                    if (busy) return@Button

                                    busy = true
                                    status = "Menyiapkan ekspor..."
                                    outputPath = null
                                    exportedFile = null
                                    savedUri = null

                                    val output = File(
                                        cacheDir,
                                        "BAIM_VIDEO_${System.currentTimeMillis()}.mp4"
                                    )

                                    val listener = object : Transformer.Listener {

                                        override fun onCompleted(
                                            composition: Composition,
                                            exportResult: ExportResult
                                        ) {
                                            busy = false
                                            exportProgress = 100
                                            status = "Ekspor berhasil diselesaikan"
                                            outputPath = output.absolutePath
                                            exportedFile = output
                                            savedUri = null

                                            Toast.makeText(
                                                this@MainActivity,
                                                "Video berhasil diproses",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }

                                        override fun onError(
                                            composition: Composition,
                                            exportResult: ExportResult,
                                            exportException: ExportException
                                        ) {
                                            busy = false
                                            exportProgress = 0
                                            status = "Ekspor gagal: ${exportException.message}"
                                        }
                                    }

                                    try {
                                        transformer = Transformer.Builder(
                                            this@MainActivity
                                        )
                                            .setVideoMimeType(MimeTypes.VIDEO_H264)
                                            .setAudioMimeType(MimeTypes.AUDIO_AAC)
                                            .setEncoderFactory(
                                        DefaultEncoderFactory.Builder(
                                            this@MainActivity
                                        )
                                            .setRequestedVideoEncoderSettings(
                                                VideoEncoderSettings.Builder()
                                                    .setBitrate(targetBitrate)
                                                    .build()
                                            )
                                            .build()
                                    )
                                    .addListener(listener)
                                            .build()

                                        val videoEffects = if (resolutionHeight == 0) {
                                            emptyList()
                                        } else {
                                            listOf(
                                                Presentation.createForHeight(
                                                    resolutionHeight
                                                )
                                            )
                                        }

                                        val edited = EditedMediaItem.Builder(
                                            MediaItem.fromUri(uri)
                                        )
                                            .setFrameRate(targetFps)
                                            .setEffects(
                                                Effects(emptyList(), videoEffects)
                                            )
                                            .build()

                                        exportProgress = 0
                                        transformer?.start(
                                            edited,
                                            output.absolutePath
                                        )

                                        val progressHolder = ProgressHolder()
                                        val progressHandler = Handler(
                                            Looper.getMainLooper()
                                        )

                                        val progressRunnable =
                                            object : Runnable {
                                                override fun run() {
                                                    val activeTransformer =
                                                        transformer

                                                    if (busy &&
                                                        activeTransformer != null
                                                    ) {
                                                        val state =
                                                            activeTransformer.getProgress(
                                                                progressHolder
                                                            )

                                                        if (state ==
                                                            Transformer.PROGRESS_STATE_AVAILABLE
                                                        ) {
                                                            exportProgress =
                                                                progressHolder.progress
                                                        }

                                                        if (busy) {
                                                            progressHandler.postDelayed(
                                                                this,
                                                                500
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                        progressHandler.post(progressRunnable)

                                    } catch (e: Exception) {
                                        busy = false
                                        status = "Gagal memulai: ${e.message}"
                                    }
                                },
                                enabled = selectedVideo != null && !busy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Purple,
                                    disabledContainerColor = Color(0xFF343747)
                                )
                            ) {
                                Text(
                                    if (busy) "SEDANG MEMPROSES..."
                                    else "MULAI EKSPOR  →",
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            if (outputPath != null) {
                                Text(
                                    "File tersimpan sementara di:",
                                    color = Cyan,
                                    fontSize = 12.sp
                                )
                                Text(
                                    outputPath!!,
                                    color = Muted,
                                    fontSize = 10.sp
                                )

                                Button(
                                    onClick = {
                                        saveLauncher.launch(
                                            "BAIM_VIDEO_${System.currentTimeMillis()}.mp4"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("SIMPAN VIDEO PERMANEN")
                                }

                                if (savedUri != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, savedUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }

                                            startActivity(
                                                Intent.createChooser(
                                                    sendIntent,
                                                    "Bagikan video BAIM VIDEO LAB"
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("BAGIKAN VIDEO")
                                    }
                                }
                            }
                        }
                    }

                    // FOOTER
                    HorizontalDivider(color = Color(0xFF252A3B))

                    Text(
                        "BAIM VIDEO LAB  •  VERSION 1.0",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        color = Muted,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        transformer?.cancel()
        transformer = null
        super.onDestroy()
    }
}

@Composable
private fun SectionTitle(number: String, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            number,
            color = Cyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun Tag(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0x553FCECB))
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            color = Cyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
