package com.kage.studio

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.util.Locale

private val Bg = Color(0xFF090B12)
private val Panel = Color(0xFF151925)
private val Accent = Color(0xFF7657FF)
private val Muted = Color(0xFF9AA3B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KageStudioApp() }
    }
}

@Composable
private fun KageStudioApp() {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoName by remember { mutableStateOf("Nenhum vídeo selecionado") }
    var startSeconds by remember { mutableStateOf("0") }
    var endSeconds by remember { mutableStateOf("10") }
    var status by remember { mutableStateOf("Importe um vídeo para começar.") }
    var exporting by remember { mutableStateOf(false) }
    var exportedPath by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            videoUri = uri
            videoName = uri.lastPathSegment?.substringAfterLast('/') ?: "Vídeo selecionado"
            startSeconds = "0"
            endSeconds = "10"
            exportedPath = null
            status = "Vídeo carregado. Ajuste o trecho e exporte."
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Bg,
            surface = Panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("KAGESTUDIO", color = Color.White, fontSize = 23.sp)
                    Text("MOBILE VIDEO EDITOR", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                    Text("BETA 1.0", color = Muted, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 11.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PRÉVIA", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Surface(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    color = Color.Black,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (videoUri != null) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { it.isLooping = true; start() }
                                }
                            },
                            update = { view ->
                                if (view.tag != videoUri) {
                                    view.tag = videoUri
                                    view.setVideoURI(videoUri)
                                    view.setOnPreparedListener { it.isLooping = true; view.start() }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = Muted, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Sua prévia aparecerá aqui", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }

            Button(
                onClick = { picker.launch(arrayOf("video/*")) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("IMPORTAR VÍDEO")
            }

            Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ARQUIVO", color = Muted, fontSize = 11.sp, letterSpacing = 1.2.sp)
                    Text(videoName, color = Color.White, fontSize = 14.sp)
                    Text("EDITOR DE TRECHO", color = Color.White, fontSize = 15.sp)
                    Text("Defina em segundos o início e o fim do vídeo.", color = Muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startSeconds,
                            onValueChange = { value -> startSeconds = value.filter { it.isDigit() }.take(6) },
                            label = { Text("Início (s)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = endSeconds,
                            onValueChange = { value -> endSeconds = value.filter { it.isDigit() }.take(6) },
                            label = { Text("Fim (s)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("O trecho escolhido será renderizado em um novo MP4.", color = Muted, fontSize = 11.sp)
                    }
                }
            }

            Button(
                onClick = {
                    val uri = videoUri
                    val start = startSeconds.toLongOrNull()
                    val end = endSeconds.toLongOrNull()
                    if (uri == null) {
                        status = "Primeiro importe um vídeo."
                    } else if (start == null || end == null || end <= start) {
                        status = "Confira os tempos: o fim precisa ser maior que o início."
                    } else {
                        exporting = true
                        exportedPath = null
                        status = "Preparando exportação..."
                        try {
                            val outputDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                            val output = File(outputDir, "KageStudio_${System.currentTimeMillis()}.mp4")
                            val clipping = MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(start * 1000)
                                .setEndPositionMs(end * 1000)
                                .build()
                            val mediaItem = MediaItem.Builder()
                                .setUri(uri)
                                .setClippingConfiguration(clipping)
                                .build()
                            val edited = EditedMediaItem.Builder(mediaItem).build()
                            val transformer = Transformer.Builder(context)
                                .addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                                        exporting = false
                                        exportedPath = output.absolutePath
                                        status = "Exportação concluída!"
                                    }
                                    override fun onError(
                                        composition: androidx.media3.transformer.Composition,
                                        exportResult: ExportResult,
                                        exportException: ExportException
                                    ) {
                                        exporting = false
                                        status = "Falha na exportação: ${exportException.message ?: "erro desconhecido"}"
                                    }
                                })
                                .build()
                            transformer.start(edited, output.absolutePath)
                            status = "Exportando vídeo..."
                        } catch (error: Exception) {
                            exporting = false
                            status = "Não foi possível exportar: ${error.message}"
                        }
                    }
                },
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (exporting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("EXPORTANDO...")
                } else {
                    Icon(Icons.Default.SaveAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("EXPORTAR MP4")
                }
            }

            Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("STATUS", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Text(status, color = Color.White, fontSize = 13.sp)
                    if (exportedPath != null) {
                        Text("Salvo no armazenamento privado do app:", color = Muted, fontSize = 11.sp)
                        Text(exportedPath!!, color = Accent, fontSize = 10.sp)
                    }
                }
            }

            Text(
                "KageStudio Mobile • Ferramentas avançadas serão adicionadas nas próximas versões.",
                color = Muted,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
