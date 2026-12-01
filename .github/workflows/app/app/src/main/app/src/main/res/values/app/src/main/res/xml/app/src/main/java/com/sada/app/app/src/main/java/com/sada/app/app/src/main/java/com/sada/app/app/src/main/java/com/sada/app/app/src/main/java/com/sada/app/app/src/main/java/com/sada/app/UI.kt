package com.sada.app

import android.content.Context
import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SadaAppScreen(onRequestMicPermission: () -> Unit) {
    val ctx = LocalContext.current
    val recState by RecorderService.state.collectAsState()
    val notice by RecorderService.notice.collectAsState()
    val recordings by Repo.items.collectAsState()
    val playingId by AudioPlayer.playingId.collectAsState()

    var autoRecord by remember { mutableStateOf(Settings.autoRecordCalls) }
    var selectedSource by remember { mutableStateOf(Settings.source) }
    var autoFallback by remember { mutableStateOf(Settings.autoFallback) }
    var sampleRate by remember { mutableIntStateOf(Settings.sampleRate) }

    val sourcesList = listOf("AUTO", "VOICE_RECOGNITION", "VOICE_COMMUNICATION", "MIC", "UNPROCESSED")
    val ratesList = listOf(16000, 44100, 48000)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("صدى", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        ctx.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    }) {
                        Icon(Icons.Default.AccessibilityNew, contentDescription = "إمكانية الوصول")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (notice != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice.orEmpty(),
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(onClick = { RecorderService.clearNotice() }) {
                                Icon(Icons.Default.Close, contentDescription = "إغلاق")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("حالة التسجيل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (recState.recording) {
                                val sec = recState.elapsedMs / 1000L
                                val mm = sec / 60L
                                val ss = sec % 60L
                                "جاري التسجيل (${String.format(Locale.US, "%02d:%02d", mm, ss)}) — المصدر: ${recState.source}"
                            } else {
                                "متوقف — جاهز للتسجيل"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        LinearProgressIndicator(
                            progress = { if (recState.recording) recState.level.coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onRequestMicPermission()
                                    if (!recState.recording) {
                                        RecorderService.start(ctx, forceCall = false)
                                    } else {
                                        RecorderService.stop(ctx)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (recState.recording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (recState.recording) "إيقاف التسجيل" else "تسجيل صوتي")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("إعدادات المكالمات والصوت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("تسجيل المكالمات تلقائياً")
                            Switch(
                                checked = autoRecord,
                                onCheckedChange = {
                                    autoRecord = it
                                    Settings.autoRecordCalls = it
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("التبديل التلقائي بين المصادر")
                            Switch(
                                checked = autoFallback,
                                onCheckedChange = {
                                    autoFallback = it
                                    Settings.autoFallback = it
                                }
                            )
                        }

                        Text("مصدر الصوت:", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sourcesList.take(3).forEach { src ->
                                FilterChip(
                                    selected = selectedSource == src,
                                    onClick = {
                                        selectedSource = src
                                        Settings.source = src
                                    },
                                    label = { Text(src, maxLines = 1) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sourcesList.drop(3).forEach { src ->
                                FilterChip(
                                    selected = selectedSource == src,
                                    onClick = {
                                        selectedSource = src
                                        Settings.source = src
                                    },
                                    label = { Text(src, maxLines = 1) }
                                )
                            }
                        }

                        Text("معدل العينة (Hz):", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ratesList.forEach { r ->
                                FilterChip(
                                    selected = sampleRate == r,
                                    onClick = {
                                        sampleRate = r
                                        Settings.sampleRate = r
                                    },
                                    label = { Text("$r") }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { openAccessibilitySettings(ctx) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("فتح إعدادات إمكانية الوصول")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "التسجيلات المحفوظة (${recordings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (recordings.isEmpty()) {
                item {
                    Text("لا توجد تسجيلات بعد.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(recordings, key = { it.id }) { rec ->
                    val isPlaying = playingId == rec.id
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { AudioPlayer.toggle(rec) }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = "تشغيل"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.name, fontWeight = FontWeight.Medium)
                                val sec = rec.durationMs / 1000L
                                val dt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.forLanguageTag("ar-u-nu-latn"))
                                    .format(Date(rec.createdAt))
                                val statusTag = if (rec.silent) " • صامت" else ""
                                Text(
                                    text = "$sec ث • ${rec.audioSourceUsed} • $dt$statusTag",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { Repo.delete(rec.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun openAccessibilitySettings(ctx: Context) {
    ctx.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
}
