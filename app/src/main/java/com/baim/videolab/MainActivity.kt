package com.baim.videolab

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.*
import java.io.File

class MainActivity : ComponentActivity() {

    private var transformer: Transformer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var selectedVideo by remember { mutableStateOf<Uri?>(null) }
            var targetFps by remember { mutableIntStateOf(60) }
            var busy by remember { mutableStateOf(false) }
            var status by remember { mutableStateOf("Pilih video untuk memulai") }

            val picker = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                selectedVideo = uri
                status = if (uri != null) "Video berhasil dipilih" else "Belum ada video"
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF9B8CFF),
                    secondary = Color(0xFF48D9D0),
                    background = Color(0xFF090B14),
                    surface = Color(0xFF151827)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090B14))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        "BAIM VIDEO LAB",
                        color = Color.White,
                        fontSize = 27.sp
                    )

                    Text(
                        "VIDEO PROCESSING STUDIO",
                        color = Color(0xFF9B8CFF),
                        fontSize = 12.sp
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF171B2B)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Default.VideoLibrary,
                                contentDescription = null,
                                tint = Color(0xFF9B8CFF),
                                modifier = Modifier.size(42.dp)
                            )

                            Text(
                                "Import Video",
                                color = Color.White,
                                fontSize = 20.sp
                            )

                            Text(
                                "Pilih video dari penyimpanan perangkat.",
                                color = Color.LightGray
                            )

                            Button(
                                onClick = { picker.launch("video/*") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, null)
                                Spacer(Modifier.width(8.dp))
                                Text("PILIH VIDEO")
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF171B2B)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("OUTPUT FRAME RATE", color = Color(0xFF48D9D0))
                            Text(
                                "$targetFps FPS",
                                color = Color.White,
                                fontSize = 25.sp
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(24, 30, 48, 60, 90, 120, 144, 165, 180, 240)
                                    .forEach { fps ->
                                        FilterChip(
                                            selected = targetFps == fps,
                                            onClick = { targetFps = fps },
                                            label = { Text("$fps") }
                                        )
                                    }
                            }
                            Text(
                                "FPS maksimum output. Hasil tetap mengikuti FPS sumber dan kemampuan perangkat.",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF171B2B)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("STATUS", color = Color(0xFF48D9D0))
                            Text(status, color = Color.White)
                            if (busy) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val uri = selectedVideo
                            if (uri == null || busy) return@Button

                            busy = true
                            status = "Sedang memproses video..."

                            val output = File(
                                cacheDir,
                                "BAIM_${System.currentTimeMillis()}.mp4"
                            )

                            val listener = object : Transformer.Listener {
                                override fun onCompleted(
                                    composition: androidx.media3.transformer.Composition,
                                    exportResult: ExportResult
                                ) {
                                    busy = false
                                    status = "Selesai: ${output.name}"
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Video berhasil dikompresi",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                                override fun onError(
                                    composition: androidx.media3.transformer.Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException
                                ) {
                                    busy = false
                                    status = "Gagal: ${exportException.message}"
                                }
                            }

                            try {
                                transformer = Transformer.Builder(this@MainActivity)
                                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                                    .addListener(listener)
                                    .build()

                                val edited = EditedMediaItem.Builder(
                                    MediaItem.fromUri(uri)
                                )
                                    .setFrameRate(targetFps)
                                    .build()

                                transformer?.start(edited, output.absolutePath)
                            } catch (e: Exception) {
                                busy = false
                                status = "Error: ${e.message}"
                            }
                        },
                        enabled = selectedVideo != null && !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null)
                        Spacer(Modifier.width(8.dp))
                        Text("COMPRESS VIDEO")
                    }

                    Spacer(Modifier.weight(1f))

                    Text(
                        "BAIM VIDEO LAB • VERSION 1.0",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}
