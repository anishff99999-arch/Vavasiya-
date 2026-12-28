package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AssistantEmotion
import com.example.data.local.PlaylistTrackEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.NovaFlowGlowingOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBhavishyaColors
import com.example.voice.VoiceState

@Composable
fun MusicPlayerScreen(
    tracks: List<PlaylistTrackEntity>,
    activeIndex: Int,
    isPlaying: Boolean,
    recommendations: String?,
    initialVolume: Float,
    onBack: () -> Unit,
    onPlayTrack: (PlaylistTrackEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: (PlaylistTrackEntity) -> Unit,
    onAddTrack: (String, String, String) -> Unit,
    onDeleteTrack: (PlaylistTrackEntity) -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenSpotify: () -> Unit,
    onSearchYouTube: (String) -> Unit,
    onRecommend: (String) -> Unit,
) {
    val ext = LocalBhavishyaColors.current
    val current = tracks.getOrNull(activeIndex)
    var volume by remember { mutableFloatStateOf(initialVolume) }
    var searchQuery by remember { mutableStateOf("") }
    var newTitle by remember { mutableStateOf("") }
    var newArtist by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Romantic Hindi & Coding Focus") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.desc_back))
                    }
                    Column {
                        Text("Auto Song Player", style = MaterialTheme.typography.headlineMedium)
                        StatusPill(if (isPlaying) "MediaSession Active" else "Ready • Voice Controlled", if (isPlaying) ext.tealGlow else ext.violetGlow)
                    }
                }
            }

            // Now Playing Card
            item {
                GlassCard(borderColor = ext.violetGlow.copy(alpha = 0.45f)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        NovaFlowGlowingOrb(
                            voiceState = if (isPlaying) VoiceState.SPEAKING else VoiceState.IDLE,
                            emotion = if (isPlaying) AssistantEmotion.SPEAKING else AssistantEmotion.NEUTRAL,
                            amplitude = if (isPlaying) 0.7f else 0.1f,
                            size = 132.dp,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(current?.title ?: "No Track Selected", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(current?.artist ?: "Tap any song or say \"मेरा पसंदीदा गाना चला दो\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(30.dp)) }
                            Surface(
                                shape = CircleShape,
                                color = ext.cyanGlow,
                                onClick = onTogglePlayPause,
                                modifier = Modifier.size(58.dp).testTag("music_play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(30.dp)) }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume", tint = ext.cyanGlow, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Slider(value = volume, onValueChange = { volume = it; onVolumeChange(it) }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onOpenYouTube) { Text("Open YouTube") }
                            OutlinedButton(onClick = onOpenSpotify) { Text("Open Spotify") }
                        }
                    }
                }
            }

            // Music Search & AI Recommendations
            item {
                GlassCard {
                    Text("Search & AI Recommendations", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search song on YouTube...") },
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { if (searchQuery.isNotBlank()) onSearchYouTube(searchQuery) }) {
                            Text("Play")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mood,
                            onValueChange = { mood = it },
                            label = { Text("Mood for AI picks") },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRecommend(mood) }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Recommend songs", tint = ext.violetGlow)
                        }
                    }
                    if (!recommendations.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(recommendations, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Add Song to Playlist
            item {
                GlassCard {
                    Text("Add to Saved Playlist", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Song") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newArtist, onValueChange = { newArtist = it }, label = { Text("Artist") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onAddTrack(newTitle, newArtist, "$newTitle $newArtist"); newTitle = ""; newArtist = "" },
                        enabled = newTitle.isNotBlank(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Track")
                    }
                }
            }

            // Track List
            itemsIndexed(tracks, key = { _, item -> item.id }) { idx, track ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (idx == activeIndex) ext.cyanGlow.copy(alpha = 0.14f) else ext.glassFill,
                    onClick = { onPlayTrack(track) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (idx == activeIndex) ext.cyanGlow else ext.violetGlow)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium)
                            Text("${track.artist} • ${track.durationLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onToggleFavorite(track) }) {
                            Icon(
                                if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) ext.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteTrack(track) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove track")
                        }
                    }
                }
            }
        }
    }
}
