package com.myninsos.app

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MyNinsOsApp()
            }
        }
    }
}

private enum class Screen { Home, Clock, Files, Music, Weather }

@Composable
private fun MyNinsOsApp() {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(Screen.Home) }

    // Live real-time clock (every second)
    var nowText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale("ru"))
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))
        while (true) {
            val d = Date()
            nowText = timeFmt.format(d)
            dateText = dateFmt.format(d)
            delay(1000L)
        }
    }

    // Real files picked via Storage Access Framework
    val pickedFiles = remember { mutableStateListOf<Uri>() }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            if (!pickedFiles.contains(uri)) pickedFiles.add(uri)
        }
    }

    // Native MediaPlayer for music
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingUri by remember { mutableStateOf<Uri?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.release()
        }
    }

    // Real weather via Open-Meteo (Kurtamysh default)
    var weatherSummary by remember { mutableStateOf("Загрузка погоды…") }
    LaunchedEffect(Unit) {
        weatherSummary = withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=54.913&longitude=64.436&current=temperature_2m,wind_speed_10m"
                val json = JSONObject(URL(url).readText())
                val current = json.getJSONObject("current")
                val temp = current.getDouble("temperature_2m")
                val wind = current.getDouble("wind_speed_10m")
                "Куртамыш: ${temp}°C · ветер ${wind} км/ч"
            } catch (_: Exception) {
                "Погода недоступна (проверьте интернет)"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFEEF1FB), Color(0xFFE3E7F5), Color(0xFFDCE2F2))
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentScreen == Screen.Home) "MyNinsOs" else currentScreen.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(text = nowText, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(12.dp))

            when (currentScreen) {
                Screen.Home -> {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(nowText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                            Text(dateText, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(weatherSummary, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val tiles = listOf(
                        Triple("Часы", "Реальное время", Screen.Clock),
                        Triple("Файлы", "Файлы устройства (${pickedFiles.size})", Screen.Files),
                        Triple("Музыка", "Нативный плеер", Screen.Music),
                        Triple("Погода", "Open-Meteo", Screen.Weather)
                    )
                    tiles.forEach { (title, sub, target) ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable { currentScreen = target }
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text(sub, color = Color.Gray, fontSize = 13.sp)
                                }
                                Text("→")
                            }
                        }
                    }
                }

                Screen.Clock -> {
                    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(28.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(nowText, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
                            Text(dateText, color = Color.Gray)
                        }
                    }
                }

                Screen.Files -> {
                    Button(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Text("Выбрать реальные файлы")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn {
                        items(pickedFiles) { uri ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = uri.lastPathSegment ?: uri.toString(),
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }

                Screen.Music -> {
                    Button(onClick = { filePicker.launch(arrayOf("audio/*")) }) {
                        Text("Добавить аудиофайлы")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn {
                        items(pickedFiles) { uri ->
                            val isPlaying = playingUri == uri
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        mediaPlayer?.release()
                                        val mp = MediaPlayer().apply {
                                            setDataSource(context, uri)
                                            prepare()
                                            start()
                                        }
                                        mediaPlayer = mp
                                        playingUri = uri
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(uri.lastPathSegment ?: "Аудио")
                                    Text(if (isPlaying) "Играет" else "Play")
                                }
                            }
                        }
                    }
                }

                Screen.Weather -> {
                    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text("Погода", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(weatherSummary, fontSize = 18.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            AnimatedVisibility(visible = currentScreen != Screen.Home) {
                Button(
                    onClick = { currentScreen = Screen.Home },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("На главный экран")
                }
            }
        }
    }
}
