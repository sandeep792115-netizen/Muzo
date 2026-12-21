package com.muzo.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.launch

data class Track(val id: Long, val title: String, val artist: String, val uri: Uri, val duration: Long)

class MainActivity : ComponentActivity() {
    private var controller: MediaController? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ controller = future.get() }, MoreExecutors.directExecutor())
        setContent { MuzoApp(this) }
    }
    override fun onDestroy() {
        controller?.release()
        super.onDestroy()
    }
    fun play(track: Track) {
        val c = controller ?: return
        c.setMediaItem(MediaItem.Builder().setUri(track.uri).setMediaMetadata(
            MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build()
        ).build())
        c.prepare(); c.play()
    }
}

@Composable
fun MuzoApp(activity: MainActivity) {
    val context = activity
    var tab by remember { mutableStateOf("Home") }
    var tracks by remember { mutableStateOf(emptyList<Track>()) }
    var permissionGranted by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedLanguages by remember { mutableStateOf(setOf("Hindi", "English")) }
    var onboardingDone by remember { mutableStateOf(false) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) tracks = scanAudio(context)
    }
    LaunchedEffect(Unit) {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        permissionGranted = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
        if (permissionGranted) tracks = scanAudio(context)
    }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFB69CFF), secondary = Color(0xFF8BE9D0),
        background = Color(0xFF09090D), surface = Color(0xFF15151D)
    )) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF09090D)) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MUZO", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("Every Mood. Every Beat.", color = Color(0xFFB69CFF), fontSize = 12.sp)
                }
                Spacer(Modifier.height(18.dp))
                if (!onboardingDone) {
                    Text("Choose your music languages", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Select the languages you want MUZO to prioritize.", color = Color.LightGray)
                    Spacer(Modifier.height(12.dp))
                    val langs = listOf("Hindi","English","Urdu","Punjabi","Bengali","Tamil","Telugu","Malayalam","Kannada","Korean","Japanese","Chinese","Spanish","Arabic","Burmese","Nepali","Portuguese","Turkish")
                    langs.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth()) {
                            pair.forEach { lang ->
                                FilterChip(
                                    selected = selectedLanguages.contains(lang),
                                    onClick = { selectedLanguages = if (selectedLanguages.contains(lang)) selectedLanguages - lang else selectedLanguages + lang },
                                    label = { Text(lang) }, modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onboardingDone = true }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                    TextButton(onClick = { onboardingDone = true }) { Text("Skip for now") }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Home","Library","Downloads","Settings").forEach { name ->
                            FilterChip(selected = tab == name, onClick = { tab = name }, label = { Text(name) })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    when (tab) {
                        "Home" -> {
                            Text("Made for you", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Your selected languages: ${selectedLanguages.joinToString()}", color = Color.LightGray, fontSize = 12.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Discover", color = Color(0xFFB69CFF), fontWeight = FontWeight.Bold)
                            Text("Online provider integrations are not connected yet. Local playback is ready after granting audio access.", color = Color.LightGray)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { tab = "Library" }) { Text("Open local library") }
                        }
                        "Library" -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Your device music", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { tracks = scanAudio(context) }) { Icon(Icons.Default.Refresh, "Rescan", tint = Color.White) }
                            }
                            if (!permissionGranted) {
                                Button(onClick = {
                                    val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
                                    permissions.launch(p)
                                }) { Text("Allow music access") }
                            } else if (tracks.isEmpty()) {
                                Text("No local audio found. Add music to your device and rescan.", color = Color.LightGray)
                            } else {
                                LazyColumn {
                                    items(tracks) { track ->
                                        Row(Modifier.fillMaxWidth().clickable { activity.play(track) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(44.dp).background(Color(0xFF252333), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.MusicNote, null, tint = Color(0xFFB69CFF))
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(track.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                Text(track.artist, color = Color.LightGray, fontSize = 12.sp, maxLines = 1)
                                            }
                                            Icon(Icons.Default.PlayArrow, null, tint = Color.White)
                                        }
                                        HorizontalDivider(color = Color(0xFF292933))
                                    }
                                }
                            }
                        }
                        "Downloads" -> {
                            Text("Downloads", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Offline downloads will be enabled for sources that explicitly authorize downloading. Device files are available in Library.", color = Color.LightGray)
                        }
                        else -> {
                            Text("Settings", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Preferred languages", color = Color.LightGray)
                            langsSettings(selectedLanguages) { selectedLanguages = it }
                            Text("Strict-language recommendation filtering and online language classification will be added with the discovery provider integration.", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun langsSettings(selected: Set<String>, onChange: (Set<String>) -> Unit) {
    val langs = listOf("Hindi","English","Urdu","Punjabi","Bengali","Tamil","Telugu","Malayalam","Kannada","Korean","Japanese","Chinese","Spanish","Arabic","Burmese","Nepali")
    Column {
        langs.chunked(2).forEach { row ->
            Row {
                row.forEach { lang ->
                    FilterChip(selected = selected.contains(lang), onClick = {
                        onChange(if (selected.contains(lang)) selected - lang else selected + lang)
                    }, label = { Text(lang) }, modifier = Modifier.padding(end = 5.dp))
                }
            }
        }
    }
}

fun scanAudio(context: Context): List<Track> {
    val result = mutableListOf<Track>()
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION)
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    context.contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
        val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        while (c.moveToNext()) {
            val id = c.getLong(idCol)
            result += Track(id, c.getString(titleCol) ?: "Unknown title", c.getString(artistCol) ?: "Unknown artist",
                Uri.withAppendedPath(collection, id.toString()), c.getLong(durationCol))
        }
    }
    return result
}
