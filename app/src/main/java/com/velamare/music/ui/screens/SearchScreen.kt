package com.velamare.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationMs
import com.velamare.music.ui.SearchUiState
import com.velamare.music.ui.theme.VelamareColors

@Composable
fun SearchScreen(
    query: String,
    searchState: SearchUiState,
    activeTrackId: String,
    downloadedTrackIds: Set<String>,
    activeDownloadProgress: Map<String, Float>,
    bottomContentPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VelamareColors.ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Search",
            color = VelamareColors.InkPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = "Songs, artists, or albums...",
                    color = VelamareColors.InkSecondary,
                    fontSize = 14.sp,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = VelamareColors.InkSecondary,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = VelamareColors.InkSecondary,
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VelamareColors.ObsidianCard,
                unfocusedContainerColor = VelamareColors.ObsidianCard,
                focusedBorderColor = VelamareColors.CoralAccent,
                unfocusedBorderColor = VelamareColors.ObsidianBorder,
                focusedTextColor = VelamareColors.InkPrimary,
                unfocusedTextColor = VelamareColors.InkPrimary,
                cursorColor = VelamareColors.CoralAccent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(14.dp))

        when (searchState) {
            SearchUiState.Idle -> {
                val quickQueries = listOf("Hindia", "Nadin Amizah", "Daniel Caesar", "Frank Ocean", "Laufey")
                Text(
                    text = "Quick picks",
                    color = VelamareColors.InkSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickQueries.forEach { suggestion ->
                        Surface(
                            color = VelamareColors.ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                            onClick = { onQueryChange(suggestion) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = VelamareColors.InkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = suggestion,
                                    color = VelamareColors.InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            SearchUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = VelamareColors.CoralAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Searching YouTube Music & Device...",
                            color = VelamareColors.InkSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            is SearchUiState.Empty -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No tracks found for \"${searchState.query}\"",
                        color = VelamareColors.InkSecondary,
                        fontSize = 14.sp,
                    )
                }
            }

            is SearchUiState.Error -> {
                Surface(
                    color = VelamareColors.ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VelamareColors.CoralAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Search failed",
                            color = VelamareColors.InkPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = searchState.message,
                            color = VelamareColors.InkSecondary,
                            fontSize = 12.5.sp,
                        )
                        Surface(
                            color = VelamareColors.InkPrimary,
                            shape = RoundedCornerShape(percent = 50),
                            onClick = onSubmitSearch,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry",
                                    tint = VelamareColors.ObsidianBg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Retry",
                                    color = VelamareColors.ObsidianBg,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            is SearchUiState.Results -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(items = searchState.tracks, key = { it.id }) { track ->
                        val isActive = track.id == activeTrackId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPlayTrack(track, searchState.tracks) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VelamareColors.ObsidianCard),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (track.artworkModel != null) {
                                    AsyncImage(
                                        model = track.artworkModel,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = VelamareColors.InkSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = if (isActive) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                val badge = if (track.sourceType == SourceType.LOCAL_DEVICE) "Local" else "YT Music"
                                val detail = listOfNotNull(
                                    track.artist,
                                    track.album.takeIf { it.isNotBlank() },
                                    badge,
                                ).joinToString(" · ")
                                Text(
                                    text = detail,
                                    color = VelamareColors.InkSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (track.sourceType != SourceType.LOCAL_DEVICE) {
                                val dlProgress = activeDownloadProgress[track.id]
                                val isDownloaded = downloadedTrackIds.contains(track.id)
                                when {
                                    dlProgress != null -> {
                                        IconButton(
                                            onClick = { onCancelDownload(track.id) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                progress = { dlProgress.coerceIn(0.05f, 1f) },
                                                color = VelamareColors.CoralAccent,
                                                trackColor = VelamareColors.ObsidianCardHover,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    isDownloaded -> {
                                        Box(
                                            modifier = Modifier.size(34.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DownloadDone,
                                                contentDescription = "Downloaded",
                                                tint = VelamareColors.CoralSoft,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    else -> {
                                        IconButton(
                                            onClick = { onDownloadTrack(track) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "Download offline",
                                                tint = VelamareColors.InkSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onAddToPlaylist(track) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = "Add to playlist",
                                    tint = VelamareColors.InkSecondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            if (track.durationMs > 0L) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatDurationMs(track.durationMs),
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = VelamareColors.InkSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
