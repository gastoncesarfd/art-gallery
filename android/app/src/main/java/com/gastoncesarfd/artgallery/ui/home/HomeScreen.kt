package com.gastoncesarfd.artgallery.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.gastoncesarfd.artgallery.R
import com.gastoncesarfd.artgallery.data.model.ArtworkSummary
import com.gastoncesarfd.artgallery.ui.ArtworkCard
import kotlinx.coroutines.delay
import retrofit2.HttpException

private const val CAROUSEL_SIZE = 5
private const val CAROUSEL_INTERVAL_MS = 4_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onArtworkClick: (Int) -> Unit,
    onLogout: () -> Unit,
) {
    val artworks = viewModel.artworks.collectAsLazyPagingItems()
    val refresh = artworks.loadState.refresh
    val append = artworks.loadState.append

    // Si el token venció (401), volvemos al login.
    LaunchedEffect(refresh, append) {
        val error = (refresh as? LoadState.Error)?.error ?: (append as? LoadState.Error)?.error
        if ((error as? HttpException)?.code() == 401) {
            viewModel.logout()
            onLogout()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    TextButton(onClick = {
                        viewModel.logout()
                        onLogout()
                    }) { Text(stringResource(R.string.home_logout)) }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                refresh is LoadState.Loading && artworks.itemCount == 0 ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                refresh is LoadState.Error && artworks.itemCount == 0 ->
                    RetryMessage(
                        onRetry = { artworks.retry() },
                        modifier = Modifier.align(Alignment.Center),
                    )

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        FeaturedCarousel(
                            featured = artworks.itemSnapshotList.items.take(CAROUSEL_SIZE),
                            onArtworkClick = onArtworkClick,
                        )
                    }
                    items(count = artworks.itemCount, key = artworks.itemKey { it.id }) { index ->
                        artworks[index]?.let { artwork ->
                            ArtworkCard(artwork = artwork, onClick = { onArtworkClick(artwork.id) })
                        }
                    }
                    when (append) {
                        is LoadState.Loading -> item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }

                        is LoadState.Error -> item {
                            RetryMessage(onRetry = { artworks.retry() }, modifier = Modifier.fillMaxWidth())
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

/** Carrusel de obras destacadas (las primeras del listado), con avance automático. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeaturedCarousel(
    featured: List<ArtworkSummary>,
    onArtworkClick: (Int) -> Unit,
) {
    if (featured.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { featured.size })

    LaunchedEffect(featured.size) {
        while (featured.size > 1) {
            delay(CAROUSEL_INTERVAL_MS)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % featured.size)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.home_featured), style = MaterialTheme.typography.titleLarge)
        HorizontalPager(state = pagerState, pageSpacing = 12.dp) { page ->
            val artwork = featured[page]
            ArtworkCard(artwork = artwork, onClick = { onArtworkClick(artwork.id) }, imageHeight = 200.dp)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(featured.size) { index ->
                val color = if (pagerState.currentPage == index) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun RetryMessage(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.common_error_loading))
        Button(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
    }
}
