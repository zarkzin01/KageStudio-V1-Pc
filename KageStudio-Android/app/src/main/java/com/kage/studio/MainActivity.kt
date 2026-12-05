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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

private val Bg = Color(0xFF090B12)
private val Panel = Color(0xFF151925)
private val Accent = Color(0xFF8B5CFF)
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
    val clips = remember { mutableStateListOf<Uri>() }
    val images = remember { mutableStateListOf<Uri>() }
    val audios = remember { mutableStateListOf<Uri>() }
    var selected by remember { mutableIntStateOf(0) }
    val videoUri = clips.getOrNull(selected)
    var start by remember { mutableStateOf("0") }
    var end by remember { mutableStateOf("10") }
    var titleText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Importe vídeos para começar.") }
    var exporting by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf<String?>(null) }

    fun keep(uri: Uri) {
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
        list.forEach { keep(it); if (!clips.contains(it)) clips.add(it) }
        if (list.isNotEmpty()) { selected = clips.lastIndex; start = "0"; end = "10"; status = "${list.size} vídeo(s) adicionados à timeline." }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
        list.forEach { keep(it); if (!images.contains(it)) images.add(it) }
        if (list.isNotEmpty()) status = "${list.size} imagem(ns)/GIF(s) adicionados à biblioteca."
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { list ->
        list.forEach { keep(it); if (!audios.contains(it)) audios.add(it) }
        if (list.isNotEmpty()) status = "${list.size} áudio(s) adicionados à biblioteca."
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel, onSurface = Color.White)) {
        Column(Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("KAGESTUDIO", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("MOBILE VIDEO EDITOR", color = Accent, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Text("BETA 1.1", color = Muted, fontSize = 11.sp)
            }
            Text("PRÉVIA", color = Muted, fontSize = 11.sp, letterSpacing = 1.4.sp)
            Surface(Modifier.fillMaxWidth().height(225.dp), color = Color.Black, shape = RoundedCornerShape(16.dp)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (videoUri != null) {
                        AndroidView(factory = { ctx -> VideoView(ctx).apply {
                            setVideoURI(videoUri)
                            setOnPreparedListener { it.isLooping = true; start() }
                        } }, update = { view ->
                            if (view.tag != videoUri) {
                                view.tag = videoUri
                                view.setVideoURI(videoUri)
                                view.setOnPreparedListener { it.isLooping = true; view.start() }
                            }
                        }, modifier = Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Movie, null, tint = Muted, modifier = Modifier.size(40.dp))
                            Text("Sua prévia aparecerá aqui", color = Muted, fontSize = 12.sp)
                        }
                    }
                    if (titleText.isNotBlank()) Text(titleText, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center).padding(12.dp))
                }
            }
            Text("O texto é uma sobreposição de prévia; ainda não é incorporado ao vídeo exportado.", color = Muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("Vídeos")
                }
                OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) { Text("Imagens/GIF") }
            }
            OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) { Text("＋ Importar músicas e áudios") }

            PanelCard("LINHA DO TEMPO • ${clips.size} clipe(s)") {
                if (clips.isEmpty()) Text("Nenhum clipe adicionado.", color = Muted, fontSize = 12.sp)
                clips.forEachIndexed { index, uri ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}.", color = Accent, fontWeight = FontWeight.Bold)
                        Text(uri.lastPathSegment?.substringAfterLast('/') ?: "Clipe", color = Color.White, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        TextButton(onClick = { selected = index; start = "0"; end = "10"; status = "Clipe ${index + 1} selecionado." }) { Text(if (selected == index) "Ativo" else "Editar") }
                        TextButton(enabled = index > 0, onClick = {
                            val item = clips.removeAt(index); clips.add(index - 1, item)
                            selected = when (selected) { index -> index - 1; index - 1 -> index; else -> selected }
                        }) { Text("↑") }
                        TextButton(enabled = index < clips.lastIndex, onClick = {
                            val item = clips.removeAt(index); clips.add(index + 1, item)
                            selected = when (selected) { index -> index + 1; index + 1 -> index; else -> selected }
                        }) { Text("↓") }
                        TextButton(onClick = {
                            clips.removeAt(index)
                            selected = if (clips.isEmpty()) 0 else selected.coerceAtMost(clips.lastIndex)
                            status = "Clipe removido."
                        }) { Text("×", color = Color(0xFFFF7777)) }
                    }
                    Divider(color = Color(0xFF303747))
                }
                Text("Selecione, reordene ou remova clipes. A exportação abaixo trabalha com o clipe ativo.", color = Muted, fontSize = 10.sp)
            }

            PanelCard("TEXTO NA PRÉVIA") {
                OutlinedTextField(value = titleText, onValueChange = { titleText = it }, label = { Text("Título ou legenda") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                TextButton(onClick = { titleText = "" }) { Text("Limpar texto") }
            }

            PanelCard("CORTE DO CLIPE ATIVO") {
                Text(videoUri?.lastPathSegment?.substringAfterLast('/') ?: "Selecione um vídeo na timeline", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it.filter(Char::isDigit).take(6) }, label = { Text("Início (s)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it.filter(Char::isDigit).take(6) }, label = { Text("Fim (s)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ContentCut, null, tint = Accent)
                    Spacer(Modifier.width(7.dp))
                    Text("Corte em segundos", color = Muted, fontSize = 11.sp)
                }
                Button(onClick = {
                    val uri = videoUri
                    val from = start.toLongOrNull()
                    val to = end.toLongOrNull()
                    if (uri == null) status = "Importe e selecione um vídeo."
                    else if (from == null || to == null || to <= from) status = "O fim precisa ser maior que o início."
                    else {
                        exporting = true; exported = null; status = "Exportando..."
                        try {
                            val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                            val file = File(dir, "KageStudio_${System.currentTimeMillis()}.mp4")
                            val clipping = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(from * 1000).setEndPositionMs(to * 1000).build()
                            val item = MediaItem.Builder().setUri(uri).setClippingConfiguration(clipping).build()
                            val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
                                override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                                    exporting = false; exported = file.absolutePath; status = "Exportação concluída!"
                                }
                                override fun onError(composition: androidx.media3.transformer.Composition, exportResult: ExportResult, exportException: ExportException) {
                                    exporting = false; status = "Erro: ${exportException.message ?: "desconhecido"}"
                                }
                            }).build()
                            transformer.start(EditedMediaItem.Builder(item).build(), file.absolutePath)
                        } catch (e: Exception) { exporting = false; status = "Falha: ${e.message}" }
                    }
                }, enabled = !exporting && videoUri != null, modifier = Modifier.fillMaxWidth()) {
                    if (exporting) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.SaveAlt, null); Spacer(Modifier.width(8.dp)); Text("EXPORTAR CLIPE MP4") }
                }
            }

            PanelCard("BIBLIOTECA DE MÍDIA") {
                Text("Imagens/GIFs importados: ${images.size}", color = Color.White, fontSize = 12.sp)
                images.forEach { Text(it.lastPathSegment?.substringAfterLast('/') ?: "Imagem", color = Muted, fontSize = 10.sp) }
                Divider(color = Color(0xFF303747))
                Text("Áudios importados: ${audios.size}", color = Color.White, fontSize = 12.sp)
                audios.forEach { Text(it.lastPathSegment?.substringAfterLast('/') ?: "Áudio", color = Muted, fontSize = 10.sp) }
                Text("A biblioteca já importa e organiza os arquivos. Mixagem de áudio, composição final de várias faixas e gravação de textos/GIFs no MP4 ainda precisam ser implementadas.", color = Muted, fontSize = 10.sp)
            }
            PanelCard("STATUS") {
                Text(status, color = Color.White, fontSize = 12.sp)
                exported?.let { Text("Salvo em: $it", color = Accent, fontSize = 10.sp) }
            }
            Text("KageStudio Mobile • desenvolvimento em andamento", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun PanelCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
