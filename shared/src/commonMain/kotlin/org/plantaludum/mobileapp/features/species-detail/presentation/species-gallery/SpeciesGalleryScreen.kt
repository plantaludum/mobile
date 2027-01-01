package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Rows3
import com.composables.icons.lucide.User
import com.composables.icons.lucide.X
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.domain.plantNames
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.ListMessage
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.NextPageFooter
import org.plantaludum.mobileapp.core.ui.components.OnNearEndOfList
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesClassification
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_error_timeout
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.species_gallery_cd_close_photo
import plantaludum.shared.generated.resources.species_gallery_cd_open_photo
import plantaludum.shared.generated.resources.species_gallery_error
import plantaludum.shared.generated.resources.species_gallery_place
import plantaludum.shared.generated.resources.species_gallery_position
import plantaludum.shared.generated.resources.species_gallery_show_grid
import plantaludum.shared.generated.resources.species_gallery_show_list
import plantaludum.shared.generated.resources.species_gallery_title
import plantaludum.shared.generated.resources.species_no_photo
import plantaludum.shared.generated.resources.species_photo_count
import plantaludum.shared.generated.resources.species_photos_loading

const val GALLERY_TITLE_TAG = "gallery-title"
const val GALLERY_COUNT_TAG = "gallery-count"
const val GALLERY_LAYOUT_TOGGLE_TAG = "gallery-layout-toggle"
const val GALLERY_GRID_TAG = "gallery-grid"
const val GALLERY_LIST_TAG = "gallery-list"
const val GALLERY_FULL_SCREEN_TAG = "gallery-full-screen"
const val GALLERY_FULL_SCREEN_CLOSE_TAG = "gallery-full-screen-close"
const val GALLERY_POSITION_TAG = "gallery-position"
const val GALLERY_CREDIT_TAG = "gallery-credit"
const val GALLERY_DATE_TAG = "gallery-date"
const val GALLERY_PLACE_TAG = "gallery-place"
const val GALLERY_IMAGE_UNAVAILABLE_TAG = "gallery-image-unavailable"

/** Tag of the photo [index] of the grid or of the list. */
fun galleryPhotoTag(index: Int) = "gallery-photo-$index"

/** Tag of the page [index] of the full-screen photo. */
fun galleryPageTag(index: Int) = "gallery-page-$index"

private const val GRID_COLUMNS = 2
private val GRID_GAP = 4.dp
private const val LIST_PHOTO_RATIO = 4f / 3f

/** Photos left under the last visible one of the grid when the next page is asked for. */
private const val GRID_NEXT_PAGE_THRESHOLD = 6

/**
 * The photo gallery of the species [taxonId]. The shell hides the bottom bar, so [contentPadding]
 * carries only the system bottom inset and this screen handles the top inset itself.
 */
@Composable
fun SpeciesGalleryScreenRoot(
    taxonId: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    viewModel: SpeciesGalleryViewModel = koinViewModel(key = "species-gallery-$taxonId", parameters = { parametersOf(taxonId) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SpeciesGalleryScreen(
        state = state,
        onAction = { action ->
            when (action) {
                SpeciesGalleryAction.OnBack -> onBack()
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Photo gallery of a species: a grid (Figma `1473:8542`) or a list (`1473:8598`) of its photos,
 * and over them the photo shown in full screen (`1473:8690`), which the system back closes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesGalleryScreen(
    state: SpeciesGalleryState,
    onAction: (SpeciesGalleryAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    val names = state.taxon?.let { plantNames(it.vernacularName, it.scientificName, LocalPlantNameDisplay.current) }
    val title = names?.first ?: stringResource(Res.string.species_gallery_title)
    // The photo that the layout left starts the layout that replaces it.
    var firstVisible by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            // The gallery stays composed under the full-screen photo to keep its position, but a
            // screen reader must not reach what the photo covers.
            modifier = Modifier.fillMaxSize().padding(contentPadding).then(if (state.shownPhoto != null) Modifier.clearAndSetSemantics {} else Modifier),
            containerColor = MaterialTheme.colorScheme.surface,
            // The shell reserves the bottom inset through contentPadding; the top bar handles the top inset.
            contentWindowInsets = WindowInsets(0),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = title,
                                fontStyle = if (names?.firstIsScientific == true) FontStyle.Italic else FontStyle.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag(GALLERY_TITLE_TAG).semantics { heading() },
                            )
                            if (state.photos.isNotEmpty()) {
                                Text(
                                    text = pluralStringResource(Res.plurals.species_photo_count, state.totalPhotos, state.totalPhotos),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.testTag(GALLERY_COUNT_TAG),
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onAction(SpeciesGalleryAction.OnBack) }) {
                            Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                        }
                    },
                    actions = {
                        if (state.photos.isNotEmpty()) {
                            val isGrid = state.layout == SpeciesGalleryLayout.GRID
                            IconButton(
                                onClick = { onAction(SpeciesGalleryAction.OnLayoutToggle) },
                                modifier = Modifier.testTag(GALLERY_LAYOUT_TOGGLE_TAG),
                            ) {
                                Icon(
                                    imageVector = if (isGrid) Lucide.Rows3 else Lucide.LayoutGrid,
                                    contentDescription = stringResource(
                                        if (isGrid) Res.string.species_gallery_show_list else Res.string.species_gallery_show_grid,
                                    ),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                )
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                when {
                    state.isLoading -> ListLoading(stringResource(Res.string.species_photos_loading))
                    state.failure != null -> ListMessage(
                        message = stringResource(
                            when (state.failure) {
                                SpeciesDetailError.NoConnection -> Res.string.feed_error_network
                                SpeciesDetailError.Timeout -> Res.string.feed_error_timeout
                                SpeciesDetailError.NotFound, SpeciesDetailError.Other -> Res.string.species_gallery_error
                            },
                        ),
                        actionLabel = stringResource(Res.string.feed_retry),
                        onAction = { onAction(SpeciesGalleryAction.OnRetry) },
                    )
                    state.hasNoPhoto -> ListMessage(message = stringResource(Res.string.species_no_photo))
                    state.layout == SpeciesGalleryLayout.GRID ->
                        PhotoGrid(state, title, firstVisible, onFirstVisible = { firstVisible = it }, onAction = onAction)
                    else -> PhotoList(state, title, formatter, firstVisible, onFirstVisible = { firstVisible = it }, onAction = onAction)
                }
            }
        }
        state.shownPhoto?.let { shown ->
            FullScreenPhoto(state, shown, title, formatter, contentPadding, onAction)
        }
    }
    SystemBackHandler(enabled = state.shownPhoto != null) { onAction(SpeciesGalleryAction.OnPhotoClosed) }
}

@Composable
private fun PhotoGrid(
    state: SpeciesGalleryState,
    speciesName: String,
    firstVisible: Int,
    onFirstVisible: (Int) -> Unit,
    onAction: (SpeciesGalleryAction) -> Unit,
) {
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = firstVisible)
    OnNearEndOfGrid(gridState) { onAction(SpeciesGalleryAction.OnNearEnd) }
    LaunchedEffect(gridState) { snapshotFlow { gridState.firstVisibleItemIndex }.collect(onFirstVisible) }
    ReturnToPhoto(state) { index ->
        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == index }) gridState.scrollToItem(index)
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        state = gridState,
        modifier = Modifier.fillMaxSize().testTag(GALLERY_GRID_TAG),
        horizontalArrangement = Arrangement.spacedBy(GRID_GAP),
        verticalArrangement = Arrangement.spacedBy(GRID_GAP),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        itemsIndexed(state.photos, key = { _, photo -> photo.id }) { index, photo ->
            Box(Modifier.aspectRatio(1f)) {
                Photo(
                    photo = photo,
                    speciesName = speciesName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().testTag(galleryPhotoTag(index)).opensPhoto { onAction(SpeciesGalleryAction.OnPhotoClick(index)) },
                )
                Text(
                    text = speciesPhotoCredit(photo),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag(GALLERY_CREDIT_TAG),
                )
            }
        }
        if (state.isLoadingNextPage || state.hasNextPageFailed) {
            item(key = "next-page", span = { GridItemSpan(maxLineSpan) }) { NextPage(state, onAction) }
        }
    }
}

@Composable
private fun PhotoList(
    state: SpeciesGalleryState,
    speciesName: String,
    formatter: LocaleFormatter,
    firstVisible: Int,
    onFirstVisible: (Int) -> Unit,
    onAction: (SpeciesGalleryAction) -> Unit,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = firstVisible)
    OnNearEndOfList(listState) { onAction(SpeciesGalleryAction.OnNearEnd) }
    LaunchedEffect(listState) { snapshotFlow { listState.firstVisibleItemIndex }.collect(onFirstVisible) }
    ReturnToPhoto(state) { index ->
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) listState.scrollToItem(index)
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().testTag(GALLERY_LIST_TAG), contentPadding = PaddingValues(bottom = 24.dp)) {
        itemsIndexed(state.photos, key = { _, photo -> photo.id }) { index, photo ->
            Column {
                Photo(
                    photo = photo,
                    speciesName = speciesName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(LIST_PHOTO_RATIO)
                        .testTag(galleryPhotoTag(index))
                        .opensPhoto { onAction(SpeciesGalleryAction.OnPhotoClick(index)) },
                )
                PhotoDetails(
                    details = speciesPhotoDetails(photo, formatter),
                    color = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
        if (state.isLoadingNextPage || state.hasNextPageFailed) {
            item(key = "next-page") { NextPage(state, onAction) }
        }
    }
}

@Composable
private fun NextPage(state: SpeciesGalleryState, onAction: (SpeciesGalleryAction) -> Unit) {
    NextPageFooter(
        isLoading = state.isLoadingNextPage,
        hasFailed = state.hasNextPageFailed,
        onRetry = { onAction(SpeciesGalleryAction.OnRetryNextPage) },
    )
}

/** Runs [scrollTo] with the photo last shown in full screen each time the full-screen photo closes. */
@Composable
private fun ReturnToPhoto(state: SpeciesGalleryState, scrollTo: suspend (index: Int) -> Unit) {
    val position by rememberUpdatedState(state.position)
    val isShown = state.shownPhoto != null
    var wasShown by remember { mutableStateOf(false) }
    LaunchedEffect(isShown) {
        if (wasShown && !isShown) scrollTo(position)
        wasShown = isShown
    }
}

/**
 * The photo shown in full screen on a dark background: its position among the photos, the photo
 * whole, and its details. A sideways swipe brings the previous or the next photo.
 */
@Composable
private fun FullScreenPhoto(
    state: SpeciesGalleryState,
    shown: Int,
    speciesName: String,
    formatter: LocaleFormatter,
    contentPadding: PaddingValues,
    onAction: (SpeciesGalleryAction) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = shown) { state.photos.size }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.drop(1).collect { onAction(SpeciesGalleryAction.OnPhotoShown(it)) }
    }
    val photo = state.photos.getOrNull(shown) ?: return
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Keeps a tap from reaching the gallery under the photo.
            .pointerInput(Unit) { detectTapGestures {} }
            .testTag(GALLERY_FULL_SCREEN_TAG)
            .padding(contentPadding),
    ) {
        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp)) {
            IconButton(
                onClick = { onAction(SpeciesGalleryAction.OnPhotoClosed) },
                modifier = Modifier.align(Alignment.CenterStart).testTag(GALLERY_FULL_SCREEN_CLOSE_TAG),
            ) {
                Icon(Lucide.X, contentDescription = stringResource(Res.string.species_gallery_cd_close_photo), tint = Color.White)
            }
            Text(
                text = stringResource(Res.string.species_gallery_position, shown + 1, state.totalPhotos),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).testTag(GALLERY_POSITION_TAG),
            )
        }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f), key = { state.photos[it].id }) { page ->
            Photo(
                photo = state.photos[page],
                speciesName = speciesName,
                contentScale = ContentScale.Fit,
                unavailableColor = Color.White,
                modifier = Modifier.fillMaxSize().testTag(galleryPageTag(page)),
            )
        }
        PhotoDetails(
            details = speciesPhotoDetails(photo, formatter),
            color = Color.White,
            iconColor = Color.White,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        )
    }
}

/** A photo, or "Image unavailable" in its place when it cannot be downloaded. */
@Composable
private fun Photo(
    photo: SpeciesPhoto,
    speciesName: String,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
    unavailableColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.imageUrl))
    val painterState by painter.state.collectAsState()
    Box(modifier, contentAlignment = Alignment.Center) {
        if (painterState is AsyncImagePainter.State.Error) {
            Text(
                text = stringResource(Res.string.feed_image_unavailable),
                style = MaterialTheme.typography.labelMedium,
                color = unavailableColor,
                modifier = Modifier.testTag(GALLERY_IMAGE_UNAVAILABLE_TAG),
            )
        } else {
            Image(painter = painter, contentDescription = speciesName, contentScale = contentScale, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Modifier.opensPhoto(onClick: () -> Unit): Modifier = background(MaterialTheme.colorScheme.surfaceContainerHigh)
    .clickable(onClickLabel = stringResource(Res.string.species_gallery_cd_open_photo), role = Role.Button, onClick = onClick)

/** The credit of a photo, then its date and its place, each on its own line and only when known. */
@Composable
private fun PhotoDetails(details: SpeciesPhotoDetails, color: Color, iconColor: Color, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DetailLine(Lucide.User, details.credit, color, iconColor, GALLERY_CREDIT_TAG)
        details.date?.let { DetailLine(Lucide.Calendar, it, color, iconColor, GALLERY_DATE_TAG) }
        details.place?.let { place ->
            val text = if (place.locality != null && place.country != null) {
                stringResource(Res.string.species_gallery_place, place.locality, place.country)
            } else {
                place.locality ?: place.country.orEmpty()
            }
            DetailLine(Lucide.MapPin, text, color, iconColor, GALLERY_PLACE_TAG)
        }
    }
}

@Composable
private fun DetailLine(icon: ImageVector, text: String, color: Color, iconColor: Color, tag: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.testTag(tag))
    }
}

/** Calls [onNearEnd] each time the grid shows one of its last photos, so that the caller loads the next page. */
@Composable
private fun OnNearEndOfGrid(state: LazyGridState, onNearEnd: () -> Unit) {
    val currentOnNearEnd by rememberUpdatedState(onNearEnd)
    val isNearEnd by remember(state) {
        derivedStateOf {
            val layout = state.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            layout.totalItemsCount > 0 && last >= layout.totalItemsCount - 1 - GRID_NEXT_PAGE_THRESHOLD
        }
    }
    // Keyed on the item count too: a page that leaves the end in view must ask for the following one.
    val itemCount by remember(state) { derivedStateOf { state.layoutInfo.totalItemsCount } }
    LaunchedEffect(isNearEnd, itemCount) {
        if (isNearEnd) currentOnNearEnd()
    }
}

private fun previewPhoto(id: Long, author: String, day: Int, locality: String?) = SpeciesPhoto(
    id = id,
    imageUrl = "https://example.org/photo-$id.jpg",
    attributionText = "$author — CC_BY",
    licenseType = "CC_BY",
    eventDate = "2026-04-$day",
    countryCode = "FR",
    locality = locality,
)

private val previewState = SpeciesGalleryState(
    taxon = SpeciesTaxon(id = "4C6QK", scientificName = "Papaver rhoeas L.", classification = SpeciesClassification(), vernacularName = "coquelicot"),
    photos = listOf(
        previewPhoto(1, "Adrian Matala", 12, "Provence-Alpes-Côte d'Azur"),
        previewPhoto(2, "Louis Aureglia", 14, "Pays de la Loire"),
        previewPhoto(3, "Adrien Cozannet", 20, null),
        previewPhoto(4, "Samuel Paitreault", 21, "Poitou-Charentes"),
        previewPhoto(5, "Augustin Soulard", 22, "Bretagne"),
    ),
    totalPhotos = 24,
    isLoading = false,
)

@Composable
private fun ScreenPreview(state: SpeciesGalleryState) {
    PlantaludumTheme { SpeciesGalleryScreen(state = state, onAction = {}) }
}

@Preview
@Composable
private fun SpeciesGalleryGridPreview() = ScreenPreview(previewState)

@Preview(locale = "fr")
@Composable
private fun SpeciesGalleryListPreview() = ScreenPreview(previewState.copy(layout = SpeciesGalleryLayout.LIST))

@Preview(locale = "fr")
@Composable
private fun SpeciesGalleryFullScreenPreview() = ScreenPreview(previewState.copy(shownPhoto = 1))

@Preview
@Composable
private fun SpeciesGalleryNextPageErrorPreview() = ScreenPreview(previewState.copy(hasNextPageFailed = true))

@Preview
@Composable
private fun SpeciesGalleryErrorPreview() = ScreenPreview(SpeciesGalleryState(isLoading = false, failure = SpeciesDetailError.NoConnection))
