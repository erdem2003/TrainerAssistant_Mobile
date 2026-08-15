package com.bitirmeprojesi.trainerasistantmobile.dataset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Veri seti hazirlama ekrani — gelistirme araci, son kullanici icin degil.
 *
 * Iki asama ayri dugmede, cunku maliyetleri cok farkli:
 *  - Videolari isleme: ML Kit, ~17 dakika, bir kere
 *  - CSV uretme: saniyeler, feature seti her degistiginde tekrar
 */
@Composable
fun DatasetScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val builder = remember { DatasetBuilder(context) }

    var progress by remember { mutableStateOf<DatasetBuilder.Progress?>(null) }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }
    var videoCount by remember { mutableStateOf(builder.listVideos().size) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Veri Seti Hazirlama", fontSize = 22.sp)

        Text(
            "Videolari su klasore koy (adb push):\n${builder.videosDir.absolutePath}",
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
        Text("Bulunan video: $videoCount", fontSize = 14.sp)

        Button(
            onClick = { videoCount = builder.listVideos().size },
            enabled = !busy,
        ) { Text("Klasoru yeniden tara") }

        Button(
            onClick = {
                busy = true
                output = ""
                scope.launch {
                    withContext(Dispatchers.Default) {
                        builder.importVideos { progress = it }
                    }
                    busy = false
                }
            },
            enabled = !busy && videoCount > 0,
        ) { Text("1. Videolari isle (ML Kit)") }

        Button(
            onClick = {
                busy = true
                scope.launch {
                    val summary = withContext(Dispatchers.Default) { builder.buildCsv() }
                    output = summary
                    busy = false
                }
            },
            enabled = !busy,
        ) { Text("2. CSV + rapor uret") }

        progress?.let { p ->
            if (!p.finished) {
                LinearProgressIndicator(
                    progress = { if (p.total == 0) 0f else p.done.toFloat() / p.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("${p.done} / ${p.total}   ${p.current}", fontSize = 12.sp)
            } else {
                Text("Isleme bitti: ${p.total} video", fontSize = 14.sp)
            }
        }

        if (output.isNotEmpty()) {
            Text(
                "Cikti: ${builder.datasetDir.absolutePath}",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            )
            Text(output, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
