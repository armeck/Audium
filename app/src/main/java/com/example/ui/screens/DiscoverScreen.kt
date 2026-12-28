package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.ItunesPodcastDto
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.formatDurationLabel
import com.example.ui.components.formatRelativeDate
import com.example.ui.viewmodel.DiscoverUiState
import com.example.ui.viewmodel.PodcastPreviewState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    discoverState: DiscoverUiState,
    previewState: PodcastPreviewState,
    subscribedFeedUrls: Set<String>,
    subscribingFeedUrl: String?,
    bottomPaddingDp: Int,
    onSearch: (String) -> Unit,
    onPreviewPodcast: (ItunesPodcastDto) -> Unit,
    onDismissPreview: () -> Unit,
    onSubscribeClick: (feedUrl: String, artworkUrl: String) -> Unit,
    onAddRssUrlClick: () -> Unit,
    onImportOpmlClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val starterTopics = listOf("News", "History", "Sports", "Science", "Technology", "Comedy")

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.nav_discover),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            },
            actions = {
                FilledTonalButton(
                    onClick = onAddRssUrlClick,
                    modifier = Modifier.testTag("add_rss_url_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RssFeed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("RSS URL")
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("discover_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                    )
                }
            },
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search podcasts by title or host") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            query = ""
                            onSearch("")
                        },
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboard?.hide()
                    onSearch(query)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("discover_search_input"),
        )

        Spacer(Modifier.height(10.dp))

        when (discoverState) {
            is DiscoverUiState.Idle -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "Browse topics",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        starterTopics.forEach { topic ->
                            AssistChip(
                                onClick = {
                                    query = topic
                                    onSearch(topic)
                                },
                                label = { Text(topic) },
                                modifier = Modifier.testTag("topic_chip_${topic.lowercase()}"),
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.RssFeed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Have a private or direct RSS link?",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = "Paste any podcast RSS feed URL to subscribe directly—great for indie shows and member feeds.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onAddRssUrlClick,
                                    modifier = Modifier.testTag("discover_card_rss_button"),
                                ) {
                                    Text(stringResource(R.string.action_add_rss))
                                }
                                OutlinedButton(
                                    onClick = onImportOpmlClick,
                                    modifier = Modifier.testTag("discover_import_opml_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FileUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import OPML")
                                }
                            }
                        }
                    }
                }
            }

            is DiscoverUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Searching podcasts...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is DiscoverUiState.Empty -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "No podcasts found for \"${discoverState.query}\"",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Try another keyword or subscribe directly with an RSS URL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            is DiscoverUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = discoverState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onSearch(query) }) {
                        Text("Try again")
                    }
                }
            }

            is DiscoverUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = (bottomPaddingDp + 24).dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = discoverState.results,
                        key = { it.feedUrl ?: it.collectionId.toString() },
                    ) { result ->
                        val feedUrl = result.feedUrl.orEmpty()
                        DiscoverResultRow(
                            podcast = result,
                            isSubscribed = feedUrl in subscribedFeedUrls,
                            isSubscribing = subscribingFeedUrl == feedUrl,
                            onPreviewClick = { onPreviewPodcast(result) },
                            onSubscribeClick = {
                                if (feedUrl.isNotBlank()) {
                                    onSubscribeClick(feedUrl, result.bestArtworkUrl)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (previewState !is PodcastPreviewState.Idle) {
        val previewPodcast = when (previewState) {
            is PodcastPreviewState.Loading -> previewState.podcast
            is PodcastPreviewState.Loaded -> previewState.podcast
            is PodcastPreviewState.Error -> previewState.podcast
            PodcastPreviewState.Idle -> null
        }
        if (previewPodcast != null) {
            val feedUrl = previewPodcast.feedUrl.orEmpty()
            DiscoverPodcastPreviewSheet(
                previewState = previewState,
                podcast = previewPodcast,
                isSubscribed = feedUrl in subscribedFeedUrls,
                isSubscribing = subscribingFeedUrl == feedUrl,
                onDismiss = onDismissPreview,
                onSubscribeClick = {
                    if (feedUrl.isNotBlank()) {
                        onSubscribeClick(feedUrl, previewPodcast.bestArtworkUrl)
                    }
                },
            )
        }
    }
}

@Composable
private fun DiscoverResultRow(
    podcast: ItunesPodcastDto,
    isSubscribed: Boolean,
    isSubscribing: Boolean,
    onPreviewClick: () -> Unit,
    onSubscribeClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreviewClick)
            .testTag("discover_result_card_${podcast.collectionId ?: 0}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PodcastArtwork(
                url = podcast.bestArtworkUrl,
                contentDescription = podcast.collectionName.orEmpty(),
                size = 64.dp,
                cornerRadius = 14.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = podcast.collectionName.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = podcast.artistName.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val genre = podcast.primaryGenreName.orEmpty()
                if (genre.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = genre,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isSubscribing) {
                CircularProgressIndicator(
                    strokeWidth = 2.5.dp,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .size(24.dp),
                )
            } else if (isSubscribed) {
                FilledTonalButton(
                    onClick = onSubscribeClick,
                    enabled = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Added")
                }
            } else {
                Button(
                    onClick = onSubscribeClick,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("subscribe_button_${podcast.collectionId ?: 0}"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverPodcastPreviewSheet(
    previewState: PodcastPreviewState,
    podcast: ItunesPodcastDto,
    isSubscribed: Boolean,
    isSubscribing: Boolean,
    onDismiss: () -> Unit,
    onSubscribeClick: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val loadedFeed = (previewState as? PodcastPreviewState.Loaded)?.feed
    val displayTitle = loadedFeed?.title?.ifBlank { null } ?: podcast.collectionName.orEmpty()
    val displayAuthor = loadedFeed?.author?.ifBlank { null } ?: podcast.artistName.orEmpty()
    val displayArtwork = loadedFeed?.artworkUrl?.ifBlank { null } ?: podcast.bestArtworkUrl

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PodcastArtwork(
                    url = displayArtwork,
                    contentDescription = displayTitle,
                    size = 76.dp,
                    cornerRadius = 16.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (displayAuthor.isNotBlank()) {
                        Text(
                            text = displayAuthor,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val genre = podcast.primaryGenreName.orEmpty()
                        if (genre.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        val epCount = loadedFeed?.episodes?.size ?: podcast.trackCount ?: 0
                        if (epCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = if (loadedFeed != null) "$epCount recent eps" else "$epCount eps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (previewState) {
                    is PodcastPreviewState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Loading show details...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    is PodcastPreviewState.Loaded -> {
                        if (previewState.feed.description.isNotBlank()) {
                            Text(
                                text = previewState.feed.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val recent = previewState.feed.episodes.take(5)
                        if (recent.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Recent episodes",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            recent.forEach { ep ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = ep.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildList {
                                        val date = formatRelativeDate(ep.publishedAtMs)
                                        if (date.isNotBlank()) add(date)
                                        val dur = formatDurationLabel(ep.durationMs)
                                        if (dur.isNotBlank()) add(dur)
                                    }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (ep.description.isNotBlank()) {
                                        Text(
                                            text = ep.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is PodcastPreviewState.Error -> {
                        Text(
                            text = "Couldn't load the full RSS preview, but you can still subscribe below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PodcastPreviewState.Idle -> Unit
                }
            }

            if (isSubscribing) {
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Subscribing...")
                }
            } else if (isSubscribed) {
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_already_subscribed_button"),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Subscribed")
                }
            } else {
                Button(
                    onClick = onSubscribeClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_subscribe_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_subscribe))
                }
            }
        }
    }
}
