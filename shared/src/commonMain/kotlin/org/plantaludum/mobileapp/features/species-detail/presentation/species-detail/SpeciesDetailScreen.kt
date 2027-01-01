package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.domain.PlantNames
import org.plantaludum.mobileapp.core.domain.SystemCalendar
import org.plantaludum.mobileapp.core.domain.plantNames
import org.plantaludum.mobileapp.core.domain.today
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.ui.components.ImageAttribution
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.PLANT_SCIENTIFIC_NAME_TAG
import org.plantaludum.mobileapp.core.ui.components.PLANT_VERNACULAR_NAME_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.explore.presentation.feed.ErrorState
import org.plantaludum.mobileapp.features.explore.presentation.feed.MessageState
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionFieldKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNode
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesClassification
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularName
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.ClassificationSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.DidYouKnowSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.LinesSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.OtherNamesSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.RecogniseSectionContent
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SeasonSectionContent
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SourcesFooter
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SourcesSheet
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SpeciesSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.VerifiedMark
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.opensSources
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_error_timeout
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.species_cd_open_gallery
import plantaludum.shared.generated.resources.species_detail_error
import plantaludum.shared.generated.resources.species_detail_from_device
import plantaludum.shared.generated.resources.species_detail_loading
import plantaludum.shared.generated.resources.species_detail_not_found
import plantaludum.shared.generated.resources.species_detail_parts_failed
import plantaludum.shared.generated.resources.species_no_photo
import plantaludum.shared.generated.resources.species_photo_count
import plantaludum.shared.generated.resources.species_photos_loading
import plantaludum.shared.generated.resources.species_section_classification
import plantaludum.shared.generated.resources.species_section_good_to_know
import plantaludum.shared.generated.resources.species_section_recognise
import plantaludum.shared.generated.resources.species_section_season
import plantaludum.shared.generated.resources.species_section_where
import kotlin.math.roundToInt

const val SPECIES_BACK_TAG = "species-back"
const val SPECIES_NOT_FOUND_BACK_TAG = "species-not-found-back"
const val SPECIES_HERO_PHOTO_TAG = "species-hero-photo"
const val SPECIES_HERO_LOADING_TAG = "species-hero-loading"
const val SPECIES_HERO_EMPTY_TAG = "species-hero-empty"
const val SPECIES_PHOTO_COUNT_TAG = "species-photo-count"
const val SPECIES_SUBTITLE_TAG = "species-subtitle"
const val SPECIES_KEY_FACT_TAG = "species-key-fact"
const val SPECIES_FROM_DEVICE_TAG = "species-from-device"
const val SPECIES_PARTS_RETRY_TAG = "species-parts-retry"
const val SPECIES_SCROLL_TAG = "species-scroll"
const val SPECIES_TOP_BAR_TAG = "species-top-bar"
const val SPECIES_TOP_BAR_NAME_TAG = "species-top-bar-name"
const val SPECIES_TOP_BAR_SUBTITLE_TAG = "species-top-bar-subtitle"

/** Prefix of the tag of a section shortcut, followed by the name of its [SpeciesSection]. */
const val SPECIES_SHORTCUT_TAG = "species-shortcut-"

private val HERO_HEIGHT = 300.dp

/** Height of the top bar, which is also the height kept free above a section reached by a shortcut. */
private val TOP_BAR_HEIGHT = 64.dp

private val TITLE_TOP_PADDING = 16.dp

private const val BAR_FADE_MILLIS = 150

private const val NAME_FAMILY_SEPARATOR = " · "

/**
 * The detail of the species [taxonId]. [onOpenGallery] opens its photo gallery, and
 * [onOpenSpecies] the detail of another species, for a look-alike. The shell hides the bottom
 * bar, so [contentPadding] carries only the system bottom inset and this screen handles the top
 * inset itself.
 */
@Composable
fun SpeciesDetailScreenRoot(
    taxonId: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onOpenSpecies: (taxonId: String) -> Unit = {},
    viewModel: SpeciesDetailViewModel = koinViewModel(key = "species-detail-$taxonId", parameters = { parametersOf(taxonId) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SpeciesDetailScreen(
        state = state,
        onAction = { action ->
            when (action) {
                SpeciesDetailAction.OnBack -> onBack()
                SpeciesDetailAction.OnPhotoClick -> onOpenGallery()
                is SpeciesDetailAction.OnLookAlikeClick -> onOpenSpecies(action.taxonId)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Species detail (Figma `1472:8311`, and `1473:8329` without a description): the header photo,
 * the names and the key facts, the section shortcuts, then the sections that have content and the
 * sources. Once the names of the header reach the place of the top bar, the bar repeats them with the family
 * under the back button. [currentMonth], from 1 to 12, is pointed out on the wheel of the months.
 */
@Composable
fun SpeciesDetailScreen(
    state: SpeciesDetailState,
    onAction: (SpeciesDetailAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
    currentMonth: Int? = remember { SystemCalendar.today().month.number },
) {
    // The status bar stays on the surface, above the photo (Figma `1472:8311`): the scrolled content is
    // clipped under it instead of showing through the clock.
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding().padding(contentPadding)) {
        when (state) {
            SpeciesDetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ListLoading(stringResource(Res.string.species_detail_loading))
            }
            SpeciesDetailState.NotFound -> NotFound(onBack = { onAction(SpeciesDetailAction.OnBack) })
            is SpeciesDetailState.Error -> ErrorState(errorMessage(state.error)) { onAction(SpeciesDetailAction.OnRetry) }
            is SpeciesDetailState.Content -> SpeciesContent(state, onAction, formatter, currentMonth)
        }
        FilledIconButton(
            onClick = { onAction(SpeciesDetailAction.OnBack) },
            modifier = Modifier.padding(8.dp).testTag(SPECIES_BACK_TAG),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
        }
    }
    (state as? SpeciesDetailState.Content)?.sourcesOf?.let { line ->
        SourcesSheet(line, onDismiss = { onAction(SpeciesDetailAction.OnSourcesDismissed) })
    }
}

@Composable
private fun errorMessage(error: SpeciesDetailError): String = stringResource(
    when (error) {
        SpeciesDetailError.NoConnection -> Res.string.feed_error_network
        SpeciesDetailError.Timeout -> Res.string.feed_error_timeout
        SpeciesDetailError.NotFound, SpeciesDetailError.Other -> Res.string.species_detail_error
    },
)

@Composable
private fun NotFound(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.height(120.dp)) { MessageState(stringResource(Res.string.species_detail_not_found)) }
        Button(onClick = onBack, modifier = Modifier.testTag(SPECIES_NOT_FOUND_BACK_TAG)) { Text(stringResource(Res.string.favorites_cd_back)) }
    }
}

@Composable
private fun SpeciesContent(
    state: SpeciesDetailState.Content,
    onAction: (SpeciesDetailAction) -> Unit,
    formatter: LocaleFormatter,
    currentMonth: Int?,
) {
    val texts = speciesSheetTexts()
    val description = (state.description as? SpeciesPart.Loaded)?.value?.takeIf { it.filledCount > 0 || it.sections.isNotEmpty() }
    val sheet = remember(description, texts) { description?.let { speciesSheet(it, texts) } }
    val nameGroups = remember(state.names) {
        (state.names as? SpeciesPart.Loaded)?.value.orEmpty().filter { it.names.isNotEmpty() }
    }
    // A taxon without any name shows its id, as on the quiz detail.
    val names = plantNames(state.taxon.vernacularName, state.taxon.scientificName, LocalPlantNameDisplay.current)
        ?: PlantNames(first = state.taxon.id, firstIsScientific = true)
    val onLineClick: (SheetLine) -> Unit = { onAction(SpeciesDetailAction.OnLineClick(it)) }

    val shortcuts = SpeciesSection.shortcuts.filter { section ->
        when (section) {
            SpeciesSection.RECOGNISE -> sheet?.recognise != null
            SpeciesSection.SEASON -> sheet?.season != null
            SpeciesSection.WHERE -> !sheet?.whereToFind.isNullOrEmpty()
            SpeciesSection.GOOD_TO_KNOW -> !sheet?.goodToKnow.isNullOrEmpty()
            else -> true
        }
    }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sectionTops = remember { mutableStateMapOf<SpeciesSection, Int>() }
    val topMargin = with(LocalDensity.current) { TOP_BAR_HEIGHT.roundToPx() }
    val titlePadding = with(LocalDensity.current) { TITLE_TOP_PADDING.roundToPx() }
    var namesTop by remember { mutableIntStateOf(Int.MAX_VALUE) }
    // The bar is shown from the moment the names enter its place, where the back button would cover their start.
    val barShown by remember(topMargin) { derivedStateOf { scrollState.value >= namesTop - topMargin } }
    fun Modifier.tracked(section: SpeciesSection) = onGloballyPositioned { sectionTops[section] = it.positionInParent().y.roundToInt() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().testTag(SPECIES_SCROLL_TAG).verticalScroll(scrollState)) {
            Hero(state.photos, names.first, onPhotoClick = { onAction(SpeciesDetailAction.OnPhotoClick) })
            TitleBlock(
                names = names,
                family = state.taxon.classification.family,
                keyFacts = sheet?.keyFacts.orEmpty(),
                onLineClick = onLineClick,
                namesInTopBar = barShown,
                modifier = Modifier.onGloballyPositioned { namesTop = it.positionInParent().y.roundToInt() + titlePadding },
            )
            if (state.isFromDevice) FromDeviceNotice()
            Shortcuts(shortcuts) { section ->
                sectionTops[section]?.let { top -> scope.launch { scrollState.animateScrollTo((top - topMargin).coerceAtLeast(0)) } }
            }
            sheet?.didYouKnow?.takeIf { it.isNotEmpty() }?.let { DidYouKnowSection(it, onLineClick) }
            sheet?.recognise?.let {
                RecogniseSectionContent(
                    recognise = it,
                    onLineClick = onLineClick,
                    onLookAlikeClick = { taxonId -> onAction(SpeciesDetailAction.OnLookAlikeClick(taxonId)) },
                    modifier = Modifier.tracked(SpeciesSection.RECOGNISE),
                )
            }
            sheet?.season?.let { SeasonSectionContent(it, currentMonth, formatter, onLineClick, Modifier.tracked(SpeciesSection.SEASON)) }
            sheet?.whereToFind?.takeIf { it.isNotEmpty() }?.let {
                LinesSection(SpeciesSection.WHERE, it, onLineClick, Modifier.tracked(SpeciesSection.WHERE))
            }
            ClassificationSection(state.taxon, Modifier.tracked(SpeciesSection.CLASSIFICATION))
            sheet?.goodToKnow?.takeIf { it.isNotEmpty() }?.let {
                LinesSection(SpeciesSection.GOOD_TO_KNOW, it, onLineClick, Modifier.tracked(SpeciesSection.GOOD_TO_KNOW))
            }
            if (nameGroups.isNotEmpty()) OtherNamesSection(nameGroups, formatter)
            SourcesFooter(sheet)
            if (state.hasFailedParts) FailedParts(onRetry = { onAction(SpeciesDetailAction.OnRetryParts) })
        }
        AnimatedVisibility(visible = barShown, enter = fadeIn(tween(BAR_FADE_MILLIS)), exit = fadeOut(tween(BAR_FADE_MILLIS))) {
            SpeciesTopBar(names, state.taxon.classification.family)
        }
    }
}

/**
 * The names and the family of the header, on the surface. It leaves its start free for the back
 * button of the screen, which is drawn over it, so the screen has one back control with or
 * without the bar.
 */
@Composable
private fun SpeciesTopBar(names: PlantNames, family: String?) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().height(TOP_BAR_HEIGHT).testTag(SPECIES_TOP_BAR_TAG)) {
        Column(Modifier.padding(start = 64.dp, end = 16.dp), verticalArrangement = Arrangement.Center) {
            Text(
                text = buildAnnotatedString {
                    if (names.firstIsScientific) withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(names.first) } else append(names.first)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(SPECIES_TOP_BAR_NAME_TAG).semantics { heading() },
            )
            val subtitle = namesSubtitle(names, family)
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(SPECIES_TOP_BAR_SUBTITLE_TAG),
                )
            }
        }
    }
}

/** The second name in italics, then the family. */
private fun namesSubtitle(names: PlantNames, family: String?): AnnotatedString = buildAnnotatedString {
    names.second?.let { withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(it) } }
    family?.takeIf { it.isNotBlank() }?.let {
        if (length > 0) append(NAME_FAMILY_SEPARATOR)
        append(it)
    }
}

/**
 * The header photo: the most recent photo with the number of photos, which opens the gallery,
 * and its credit under it. A loading placeholder stands for it until the photos are read, and a
 * placeholder without a credit when the species has none.
 */
@Composable
private fun Hero(photos: SpeciesPhotos, speciesName: String, onPhotoClick: () -> Unit) {
    val photo = (photos as? SpeciesPhotos.Loaded)?.page?.items?.firstOrNull()
    val frame = Modifier.fillMaxWidth().height(HERO_HEIGHT).background(MaterialTheme.colorScheme.surfaceContainerHigh)
    when {
        photo != null -> {
            val count = (photos as SpeciesPhotos.Loaded).page.totalElements.coerceAtLeast(photos.page.items.size.toLong()).toInt()
            Box(
                modifier = frame
                    .testTag(SPECIES_HERO_PHOTO_TAG)
                    .clickable(onClickLabel = stringResource(Res.string.species_cd_open_gallery), role = Role.Button, onClick = onPhotoClick),
                contentAlignment = Alignment.Center,
            ) {
                val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.imageUrl))
                val painterState by painter.state.collectAsState()
                Image(painter = painter, contentDescription = speciesName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (painterState is AsyncImagePainter.State.Error) {
                    Text(
                        text = stringResource(Res.string.feed_image_unavailable),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Camera, contentDescription = null, tint = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(16.dp))
                    Text(
                        text = pluralStringResource(Res.plurals.species_photo_count, count, count),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.testTag(SPECIES_PHOTO_COUNT_TAG),
                    )
                }
            }
            ImageAttribution(photo.attributionText, photo.licenseType, modifier = Modifier.padding(top = 6.dp))
        }
        photos is SpeciesPhotos.Loading -> {
            val label = stringResource(Res.string.species_photos_loading)
            Box(frame, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.testTag(SPECIES_HERO_LOADING_TAG).semantics { contentDescription = label })
            }
        }
        else -> Box(frame, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Lucide.ImageOff,
                contentDescription = stringResource(Res.string.species_no_photo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp).testTag(SPECIES_HERO_EMPTY_TAG),
            )
        }
    }
}

/**
 * The names as the choice of the species names sets them, the family after the scientific name
 * or alone under a single name, then the key facts. While [namesInTopBar], the top bar covers the
 * names and says them to a screen reader, so the names here are silent.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleBlock(
    names: PlantNames,
    family: String?,
    keyFacts: List<KeyFact>,
    onLineClick: (SheetLine) -> Unit,
    namesInTopBar: Boolean,
    modifier: Modifier = Modifier,
) {
    fun Modifier.saidUnlessInTopBar(heading: Boolean = false) = when {
        namesInTopBar -> clearAndSetSemantics {}
        heading -> semantics { heading() }
        else -> this
    }
    Column(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = TITLE_TOP_PADDING, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = names.first,
            style = MaterialTheme.typography.headlineMedium,
            fontStyle = if (names.firstIsScientific) FontStyle.Italic else FontStyle.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .testTag(if (names.firstIsScientific) PLANT_SCIENTIFIC_NAME_TAG else PLANT_VERNACULAR_NAME_TAG)
                .saidUnlessInTopBar(heading = true),
        )
        val subtitle = namesSubtitle(names, family)
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(SPECIES_SUBTITLE_TAG).saidUnlessInTopBar(),
            )
        }
        if (keyFacts.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                keyFacts.forEach { fact ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier
                                .testTag(SPECIES_KEY_FACT_TAG)
                                .opensSources { onLineClick(fact.line) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(fact.text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            if (fact.line.showsVerifiedMark) VerifiedMark()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FromDeviceNotice() {
    Text(
        text = stringResource(Res.string.species_detail_from_device),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag(SPECIES_FROM_DEVICE_TAG),
    )
}

/** One shortcut per section shown, in a row that scrolls sideways when it does not fit. */
@Composable
private fun Shortcuts(sections: List<SpeciesSection>, onClick: (SpeciesSection) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEach { section ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    text = stringResource(section.shortcutTitle()),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .testTag(SPECIES_SHORTCUT_TAG + section.name)
                        .clickable(role = Role.Button) { onClick(section) }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
        }
    }
}

private fun SpeciesSection.shortcutTitle() = when (this) {
    SpeciesSection.RECOGNISE -> Res.string.species_section_recognise
    SpeciesSection.SEASON -> Res.string.species_section_season
    SpeciesSection.WHERE -> Res.string.species_section_where
    SpeciesSection.GOOD_TO_KNOW -> Res.string.species_section_good_to_know
    else -> Res.string.species_section_classification
}

/** Said once, at the end of the detail, when the names, the photos or the description could not be loaded. */
@Composable
private fun FailedParts(onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.species_detail_parts_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry, modifier = Modifier.testTag(SPECIES_PARTS_RETRY_TAG)) {
            Text(stringResource(Res.string.feed_retry))
        }
    }
}

private val previewBook = listOf(DescriptionSource(DescriptionSourceKind.ISBN, "9782410013184"))

private fun previewGroup(path: String, vararg children: DescriptionNode) =
    DescriptionNode(path, DescriptionNodeType.GROUP, children = children.toList())

private fun previewChoice(path: String, label: String, vararg options: Pair<String, String>, verified: Boolean = true, children: List<DescriptionNode> = emptyList()) =
    DescriptionNode(
        path = path,
        type = DescriptionNodeType.FIELD,
        label = label,
        kind = DescriptionFieldKind.MULTIPLE_CHOICE,
        value = DescriptionValue.Choice(options.map { (key, optionLabel) -> ChosenOption(key, optionLabel, 1.0) }),
        sources = previewBook,
        verified = verified,
        children = children,
    )

private fun previewText(path: String, label: String, text: String, verified: Boolean = true) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, kind = DescriptionFieldKind.TEXT, value = DescriptionValue.Text(text), verified = verified)

private fun previewRange(path: String, label: String, min: Double, max: Double, unit: String) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, kind = DescriptionFieldKind.RANGE, unit = unit, value = DescriptionValue.Range(min, max), sources = previewBook, verified = true)

private fun previewLookAlike(index: Int, name: String, taxonId: String?, difference: String) = DescriptionNode(
    path = "not-confuse.confusion-threat.yes.type$index",
    type = DescriptionNodeType.ITEM,
    children = listOf(
        DescriptionNode(
            "not-confuse.confusion-threat.yes.type$index.name", DescriptionNodeType.FIELD, "Nom",
            kind = DescriptionFieldKind.TAXON_NAME, value = DescriptionValue.TaxonName(name, taxonId),
        ),
        previewText("not-confuse.confusion-threat.yes.type$index.description", "Différences", difference, verified = false),
    ),
)

private val previewTaxon = SpeciesTaxon(
    id = "4C6QK",
    scientificName = "Papaver rhoeas L.",
    classification = SpeciesClassification(order = "Ranunculales", family = "Papaveraceae", genus = "Papaver"),
    vernacularName = "Coquelicot",
)

private val previewDescription = SpeciesDescription(
    taxonId = "4C6QK",
    filledCount = 242,
    verifiedCount = 185,
    sections = listOf(
        previewGroup(
            "morphology",
            previewChoice("morphology.life-mode.dev-type", "Type de développement", "annual" to "annuelle"),
            previewRange("morphology.outlook.maximal-height", "Hauteur maximale", 0.0, 80.0, "cm"),
            previewChoice(
                "morphology.vegetative.type", "Type de plante", "herbaceous" to "herbacée",
                children = listOf(
                    previewChoice("morphology.vegetative.type.herbaceous.stature", "Stature", "erect" to "érigée"),
                    previewChoice("morphology.vegetative.type.herbaceous.hair", "Tige poilue", "yes" to "oui", verified = false),
                ),
            ),
            previewChoice("morphology.vegetative.leaves.phyllotaxy", "Phyllotaxie", "alternate" to "alterne"),
            previewGroup(
                "morphology.reproductive.flower.inflorescence",
                previewChoice("morphology.reproductive.flower.inflorescence.type", "Type d'inflorescence", "solitary" to "fleur solitaire"),
                previewChoice("morphology.reproductive.flower.inflorescence.petals", "Nombre de pétales", "four" to "4"),
                previewChoice("morphology.reproductive.flower.inflorescence.color", "Couleur des pétales", "red" to "rouge"),
                previewChoice("morphology.reproductive.flower.inflorescence.sepals", "Nombre de sépales", "two" to "2", verified = false),
                previewChoice("morphology.reproductive.flower.inflorescence.stamens", "Étamines", "many" to "nombreuses", verified = false),
            ),
            previewChoice("morphology.reproductive.flower.fruit.type", "Type de fruit", "capsule" to "capsule"),
            previewChoice("morphology.reproductive.flower.season-flower", "Saison de floraison", "may" to "mai", "june" to "juin", "july" to "juillet", "august" to "août"),
            previewChoice("morphology.reproductive.flower.season-fruit", "Saison de fructification", "july" to "juillet", "august" to "août", "september" to "septembre", "october" to "octobre"),
        ),
        previewGroup(
            "ecology",
            previewText("ecology.habitat.preferred-habitat", "Habitats préférentiels", "Grandes cultures, décombres, jachères, friches, potagers, talus."),
            previewRange("ecology.habitat.amplitude", "Altitude", 0.0, 1700.0, "m"),
            previewChoice("ecology.preferences.light", "Lumière", "full-sun" to "plein soleil", verified = false),
            previewChoice("ecology.reprod.pollination", "Pollinisation", "insects" to "par les insectes", verified = false),
        ),
        previewGroup("repartition", previewChoice("repartition.indigenous", "Indigénat", "indigenous" to "indigène")),
        previewGroup(
            "properties",
            previewText("properties.anecdote", "Anecdote", "Originaire d'Orient, le coquelicot s'est répandu dans toute l'Europe par la culture des céréales d'hiver."),
            previewText("properties.property", "Propriétés", "Cousin du pavot à opium, il contient des alcaloïdes en quantité beaucoup plus faible.", verified = false),
            previewChoice("properties.usages", "Usages", "ornament" to "ornement et décoration"),
        ),
        previewGroup(
            "not-confuse",
            DescriptionNode(
                "not-confuse.confusion-threat.yes", DescriptionNodeType.LIST,
                children = listOf(
                    previewLookAlike(0, "Papaver dubium", "6SDQP", "Pétales plus pâles, capsule allongée."),
                    previewLookAlike(1, "Papaver argemone", null, "Pétales étroits, capsule hérissée de soies."),
                ),
            ),
        ),
    ),
)

private fun previewNames(language: String, vararg names: String) = VernacularNameGroup(language, names.map { VernacularName(it) })

private val previewNameGroups = listOf(
    previewNames("fr", "Coquelicot", "Pavot coquelicot", "Ponceau"),
    previewNames("en", "Common poppy", "Corn poppy", "Field poppy"),
    previewNames("de", "Klatschmohn"),
    previewNames("es", "Amapola"),
)

private val previewPhotos = SpeciesPhotos.Loaded(
    SpeciesPhotosPage(
        items = listOf(SpeciesPhoto(1, "", "Adrian Matala — CC_BY_NC", "CC_BY_NC", eventDate = "2026-04-12")),
        page = 0,
        size = 20,
        totalElements = 24,
        totalPages = 2,
    ),
)

@Preview(heightDp = 3200)
@Composable
private fun SpeciesDetailFullSheetPreview() {
    PlantaludumTheme(darkTheme = false) {
        SpeciesDetailScreen(
            state = SpeciesDetailState.Content(
                taxon = previewTaxon,
                names = SpeciesPart.Loaded(previewNameGroups),
                description = SpeciesPart.Loaded(previewDescription),
                photos = previewPhotos,
            ),
            onAction = {},
            currentMonth = 6,
        )
    }
}

@Preview(heightDp = 1200)
@Composable
private fun SpeciesDetailWithoutDescriptionPreview() {
    PlantaludumTheme(darkTheme = false) {
        SpeciesDetailScreen(
            state = SpeciesDetailState.Content(
                taxon = previewTaxon.copy(
                    scientificName = "Ginkgo biloba L.",
                    classification = SpeciesClassification(order = "Ginkgoales", family = "Ginkgoaceae", genus = "Ginkgo"),
                    vernacularName = "Arbre aux quarante écus",
                ),
                names = SpeciesPart.Loaded(listOf(previewNames("fr", "Arbre aux quarante écus", "Ginkgo"), previewNames("en", "Maidenhair tree"))),
                description = SpeciesPart.Loaded(SpeciesDescription("4C6QK", 0, 0, emptyList())),
                photos = previewPhotos,
            ),
            onAction = {},
            currentMonth = 6,
        )
    }
}

@Preview(widthDp = 412)
@Composable
private fun SpeciesTopBarPreview() {
    PlantaludumTheme(darkTheme = false) {
        SpeciesTopBar(PlantNames(first = "Coquelicot", second = "Papaver rhoeas L."), family = "Papaveraceae")
    }
}

@Preview
@Composable
private fun SpeciesDetailNotFoundPreview() {
    PlantaludumTheme(darkTheme = false) { SpeciesDetailScreen(SpeciesDetailState.NotFound, onAction = {}) }
}
