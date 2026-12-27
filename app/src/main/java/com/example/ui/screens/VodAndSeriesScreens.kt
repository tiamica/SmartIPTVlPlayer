package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.ChannelItemEntity
import com.example.data.local.MediaKind
import com.example.data.local.ProviderProfileEntity
import com.example.data.network.XtreamEpisodeDto
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.tv.tvFocusOutline
import com.example.ui.viewmodel.SeriesDetailUiState
import com.example.ui.viewmodel.VodDetailUiState
import java.util.Locale

@Composable
fun VodCatalogScreen(
    mediaKind: String,
    activeProvider: ProviderProfileEntity?,
    categories: List<CategoryEntity>,
    selectedCategoryId: String,
    searchQuery: String,
    items: List<ChannelItemEntity>,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddProviderClick: () -> Unit,
    onItemClick: (ChannelItemEntity) -> Unit,
    onToggleFavorite: (ChannelItemEntity) -> Unit
) {
    val isMovies = mediaKind == MediaKind.MOVIE
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag(if (isMovies) "movies_screen" else "series_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(if (isMovies) R.string.nav_movies else R.string.nav_series),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (items.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(8.dp), color = ObsidianCard) {
                    Text(
                        text = "${items.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (activeProvider == null) {
            EmptyPortalState(
                title = stringResource(if (isMovies) R.string.empty_movies_title else R.string.empty_series_title),
                subtitle = stringResource(if (isMovies) R.string.empty_movies_subtitle else R.string.empty_series_subtitle),
                actionLabel = stringResource(R.string.action_add_provider),
                onAction = onAddProviderClick
            )
            return
        }

        SearchFilterBar(
            query = searchQuery,
            hint = stringResource(if (isMovies) R.string.search_movies_hint else R.string.search_series_hint),
            onQueryChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        CategoryChipStrip(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onSelectCategory = onSelectCategory
        )

        if (items.isEmpty()) {
            EmptyPortalState(
                title = stringResource(if (isMovies) R.string.empty_movies_title else R.string.empty_series_title),
                subtitle = stringResource(if (isMovies) R.string.empty_movies_subtitle else R.string.empty_series_subtitle)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 126.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.compositeId }) { item ->
                    PosterCard(
                        item = item,
                        isMovies = isMovies,
                        onClick = { onItemClick(item) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCard(
    item: ChannelItemEntity,
    isMovies: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusOutline(shape = cardShape)
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
        ) {
            if (item.logoUrl.isNotBlank()) {
                AsyncImage(
                    model = item.logoUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = if (isMovies) Icons.Filled.Movie else Icons.Filled.Tv,
                    contentDescription = null,
                    tint = ElectricCyan.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
            )

            if (item.rating.isNotBlank() && item.rating != "0") {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = item.rating.take(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (item.isFavorite) AmberGold else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (item.containerExtension.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = ElectricCyan.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.containerExtension.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailSheet(
    movie: ChannelItemEntity,
    detailState: VodDetailUiState,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    val detail = (detailState as? VodDetailUiState.Success)?.detail
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard),
                    contentAlignment = Alignment.Center
                ) {
                    val img = detail?.coverUrl?.ifBlank { movie.logoUrl } ?: movie.logoUrl
                    if (img.isNotBlank()) {
                        AsyncImage(
                            model = img,
                            contentDescription = movie.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = ElectricCyan)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = movie.name, style = MaterialTheme.typography.titleLarge)
                    val meta = listOfNotNull(
                        detail?.releaseDate?.takeIf { it.isNotBlank() },
                        detail?.duration?.takeIf { it.isNotBlank() },
                        movie.categoryName.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    val rating = detail?.rating?.ifBlank { movie.rating } ?: movie.rating
                    if (rating.isNotBlank() && rating != "0") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = rating, style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        }
                    }
                    val genre = detail?.genre?.ifBlank { movie.genre } ?: movie.genre
                    if (genre.isNotBlank()) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (movie.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (movie.isFavorite) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (detailState is VodDetailUiState.Loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Text("Loading movie details…", style = MaterialTheme.typography.bodySmall)
                }
            }

            val plot = detail?.plot?.ifBlank { movie.plot } ?: movie.plot
            if (plot.isNotBlank()) {
                Text(
                    text = plot,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    onDismiss()
                    onPlay()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("movie_play_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play Movie", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailSheet(
    series: ChannelItemEntity,
    detailState: SeriesDetailUiState,
    onPlayEpisode: (XtreamEpisodeDto) -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    val detail = (detailState as? SeriesDetailUiState.Success)?.detail
    val seasonNumbers = remember(detail) { detail?.seasons?.keys?.toList().orEmpty() }
    var selectedSeason by remember { mutableIntStateOf(seasonNumbers.firstOrNull() ?: 1) }

    LaunchedEffect(seasonNumbers) {
        if (seasonNumbers.isNotEmpty() && selectedSeason !in seasonNumbers) {
            selectedSeason = seasonNumbers.first()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = series.name, style = MaterialTheme.typography.titleLarge)
                    val subtitle = listOfNotNull(
                        series.genre.takeIf { it.isNotBlank() },
                        series.releaseYear.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (series.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (series.isFavorite) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when (detailState) {
                is SeriesDetailUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }

                is SeriesDetailUiState.Error -> {
                    Text(
                        text = detailState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastCrimson,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }

                is SeriesDetailUiState.Success -> {
                    val plot = detailState.detail.plot.ifBlank { series.plot }
                    if (plot.isNotBlank()) {
                        Text(
                            text = plot,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (seasonNumbers.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(seasonNumbers) { sNum ->
                                FilterChip(
                                    selected = selectedSeason == sNum,
                                    onClick = { selectedSeason = sNum },
                                    label = { Text("Season $sNum") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                        selectedLabelColor = ElectricCyan
                                    )
                                )
                            }
                        }
                    }

                    val episodes = detailState.detail.seasons[selectedSeason].orEmpty()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(episodes, key = { it.id }) { ep ->
                            val epShape = RoundedCornerShape(12.dp)
                            Surface(
                                shape = epShape,
                                color = ObsidianCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusOutline(shape = epShape)
                                    .clip(epShape)
                                    .clickable {
                                        onDismiss()
                                        onPlayEpisode(ep)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ElectricCyan.copy(alpha = 0.14f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = ElectricCyan
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "E${ep.episodeNum} • ${ep.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (ep.duration.isNotBlank() || ep.plot.isNotBlank()) {
                                            Text(
                                                text = ep.plot.ifBlank { ep.duration },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SeriesDetailUiState.Idle -> Unit
            }
        }
    }
}
