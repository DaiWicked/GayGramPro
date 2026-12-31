package org.gaygram.glass

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.LocalGroupedListBackgroundAlpha
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import kotlin.math.roundToInt
import io.github.neoruaa.glasmio.glass.ControlLensPaintedBackground
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.ModifierLocalControlLensBackground
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.conditionalLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.scrollEdgeContentFade
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdgeState
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import kotlinx.coroutines.delay
import org.telegram.ui.glass.ExtensionCenterHost
import org.telegram.ui.glass.ExtensionItemModel

/**
 * Extension center rebuilt as a Glasmio page with a real liquid-glass control layer:
 *  - fixed header: glass back button (static ambient backdrop) + one glass panel holding the
 *    transparent search field and category pills, so the panel stays visible while the list scrolls,
 *  - the scrolling ambient backdrop + grouped list are the single pageBackdrop source, bounded to
 *    the top control band (no full-page capture),
 *  - grouped list rows stay solid for readability and skip per-row switch lens shaders,
 *  - the glass panel is a sibling of the recorded layer, never inside it.
 */
@Composable
fun ExtensionCenterScreen(host: ExtensionCenterHost) {
    val dark = host.isDarkTheme()
    val accentColor = Color(host.getAccentColor())
    val colorScheme = remember(dark, accentColor) { glasmioColorScheme(isDark = dark, accent = accentColor) }
    val layoutDirection = if (host.isRTL()) LayoutDirection.Rtl else LayoutDirection.Ltr

    // AndroidManifest uses supportsRtl=false (Telegram mirrors native pages manually), so the
    // platform View layoutDirection is forced to LTR. Provide the direction directly to Compose
    // so rows, paddings, the back button and the disclosure chevron follow the in-app locale.
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    GlasmioTheme(isDark = dark, colorScheme = colorScheme) {
        val colors = LocalGlassColors.current
        var query by remember { mutableStateOf("") }
        var category by remember { mutableIntStateOf(host.getInitialCategory()) }
        var models by remember { mutableStateOf(host.loadItems("", category)) }
        var initialLoadDone by remember { mutableStateOf(false) }
        var reloadToken by remember { mutableIntStateOf(0) }
        var appliedQuery by remember { mutableStateOf("") }
        val listState = rememberLazyListState()
        val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
        val blurActive by remember { derivedStateOf { scrollEdge.value > 0f } }

        LaunchedEffect(query, category, reloadToken) {
            // models already holds the initial host.loadItems("", category) result.
            if (!initialLoadDone) {
                initialLoadDone = true
                return@LaunchedEffect
            }
            val target = query.trim()
            if (target != appliedQuery) {
                delay(60L)
            }
            models = host.loadItems(target, category)
            appliedQuery = target
        }

        LaunchedEffect(category) {
            if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                listState.scrollToItem(0)
            }
        }

        val sections = remember(models) { groupExtensionModels(models) }
        // Flatten sections into row-level lazy items. Keeping a whole section in one item
        // composes every row of that section (layout, draw, accessibility semantics and
        // prefetch cost) even when only one row is visible, which makes scrolling expensive.
        val entries = remember(sections) { flattenExtensionSections(sections) }

        val headerInsets = WindowInsets.statusBars
        val headerTop = headerInsets.asPaddingValues().calculateTopPadding()
        val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val density = LocalDensity.current
        var overlayHeightPx by remember { mutableIntStateOf(0) }
        val overlayHeight = if (overlayHeightPx > 0) {
            with(density) { overlayHeightPx.toDp() }
        } else {
            headerTop + 174.dp
        }
        val contentTop = overlayHeight + 10.dp
        val contentBottom = 28.dp + 24.dp + navigationBottom
        // Only the top band behind the fixed glass control panel is captured into pageBackdrop;
        // the list itself draws normally below it.
        val captureHeight = overlayHeight + 10.dp
        val headerHeight = headerTop + 62.dp
        val fadeTop = (overlayHeight - 48.dp).coerceAtLeast(headerTop)
        val toolbarBackdrop = rememberLayerBackdrop()
        val pageBackdrop = rememberLayerBackdrop()
        val toolbarAmbient = remember(dark) {
            Brush.verticalGradient(
                if (dark) {
                    listOf(Color(0xFF111E33), Color(0xFF0B1220))
                } else {
                    listOf(Color(0xFFE3EFFF), Color(0xFFEEF3FA))
                }
            )
        }

        CompositionLocalProvider(
            LocalGroupedListBackgroundAlpha provides if (dark) 0.86f else 0.90f
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Static ambient strip for the glass back button only. Recording just the top
                // header strip avoids drawing a second full-screen ambient bitmap while still
                // giving the button colour to refract; it never records the scrolling list.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight + 40.dp)
                        .align(Alignment.TopCenter)
                        .layerBackdrop(toolbarBackdrop, reuseContent = true)
                        .trackBackdropPosition(toolbarBackdrop)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(toolbarAmbient)
                    )
                }

                // The single page backdrop source: ambient backdrop + scrolling grouped list.
                // Reuse the recorded page display list for both the visible draw and the bounded
                // top capture so child DrawModifierNodes do not execute twice per scroll frame.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .conditionalLayerBackdrop(
                            backdrop = pageBackdrop,
                            captureEnabled = true,
                            maxCaptureHeight = captureHeight,
                            reuseContent = true,
                        )
                        .trackBackdropPosition(pageBackdrop)
                ) {
                    AmbientBackdrop(dark = dark)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .scrollEdgeContentFade(
                                progress = { scrollEdge.value },
                                headerHeight = overlayHeight,
                                headerTop = fadeTop,
                            ),
                        contentPadding = PaddingValues(
                            start = IosPageHorizontalPadding,
                            top = contentTop,
                            end = IosPageHorizontalPadding,
                            bottom = contentBottom,
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        flingBehavior = rememberGlasmioFlingBehavior(),
                    ) {
                        items(
                            items = entries,
                            key = { entry -> entry.key },
                            contentType = { entry -> entry.contentType },
                        ) { entry ->
                            when (entry) {
                                is ExtensionListEntry.Gap -> {
                                    Spacer(Modifier.fillMaxWidth().height(14.dp))
                                }
                                is ExtensionListEntry.Header -> {
                                    GlasmioPreferenceGroupTitle(entry.text)
                                }
                                is ExtensionListEntry.Row -> {
                                    ExtensionRowView(
                                        entry = entry,
                                        colors = colors,
                                        accentColor = accentColor,
                                        onItemClick = { item ->
                                            host.onItemClick(item)
                                            reloadToken++
                                        },
                                        onHaptic = { type -> host.performHaptic(type) },
                                    )
                                }
                                is ExtensionListEntry.Footer -> {
                                    GlasmioGroupedTableFooter(entry.text)
                                }
                            }
                        }

                        if (entries.isEmpty()) {
                            item(key = "extension_empty", contentType = "empty") {
                                Text(
                                    text = "没有匹配的扩展功能",
                                    style = IosTypography.subheadline,
                                    color = colors.secondaryContent,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                )
                            }
                        }
                    }
                }

                // Top progressive blur over the same bounded pageBackdrop; matches the previous
                // GlasmioPageBody look while reusing the capture that also feeds the glass panel.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(overlayHeight)
                        .align(Alignment.TopCenter)
                        .progressiveBlurBackdrop(
                            backdrop = pageBackdrop,
                            active = blurActive,
                            alpha = { scrollEdge.value },
                        )
                )

                // Fixed control layer: sibling of the recorded page, never part of its subtree.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .onSizeChanged { overlayHeightPx = it.height }
                        .windowInsetsPadding(headerInsets)
                ) {
                    GlasmioBackdropProvider(toolbarBackdrop) {
                        GlasmioTopBar(
                            title = host.getTitle(),
                            modifier = Modifier.fillMaxWidth(),
                            collapseProgress = 1f,
                            navigation = {
                                GlasmioIconButton({
                                        host.performHaptic(ExtensionCenterHost.HAPTIC_TICK)
                                        host.onNavigateBack()
                                    }) {
                                    SfIcon(
                                        systemName = "chevron.left",
                                        contentDescription = "返回",
                                        modifier = Modifier.offset(x = (-2).dp),
                                        mirrored = true,
                                    )
                                }
                            },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = IosPageHorizontalPadding,
                                end = IosPageHorizontalPadding,
                                top = 4.dp,
                                bottom = 10.dp,
                            )
                    ) {
                        // The only scrolling-content glass consumer: search + categories live
                        // inside one continuous glass panel, with transparent controls so the
                        // liquid material stays visible behind the text.
                        GlasmioBackdropProvider(pageBackdrop) {
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                material = NavigationGlassMaterial.RegularSmall,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ExtensionSearchField(
                                        value = query,
                                        onValueChange = { query = it },
                                        colors = colors,
                                        onClearHaptic = { host.performHaptic(ExtensionCenterHost.HAPTIC_TICK) },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(
                                                colors.content.copy(
                                                    alpha = if (dark) 0.10f else 0.08f,
                                                )
                                            )
                                    )
                                    CategoryChips(
                                        host = host,
                                        selected = category,
                                        accentColor = accentColor,
                                        colors = colors,
                                        onSelected = { category = it },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ExtensionSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    colors: GlassColors,
    onClearHaptic: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SfIcon(
            systemName = "magnifyingglass",
            contentDescription = null,
            size = 17.dp,
            tint = colors.secondaryContent,
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = "搜索扩展功能",
                    style = IosTypography.body,
                    color = colors.tertiaryContent,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = IosTypography.body.copy(
                    color = colors.content,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clickable {
                        onClearHaptic()
                        onValueChange("")
                    },
                contentAlignment = Alignment.Center,
            ) {
                SfIcon(
                    systemName = "xmark",
                    contentDescription = "清除",
                    size = 15.dp,
                    tint = colors.secondaryContent,
                )
            }
        }
    }
}

@Composable
private fun CategoryChips(
    host: ExtensionCenterHost,
    selected: Int,
    accentColor: Color,
    colors: GlassColors,
    onSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (index in 0 until host.getCategoryCount()) {
            val isSelected = index == selected
            val pillShape = RoundedCornerShape(50)
            val chipBg = if (isSelected) accentColor.copy(alpha = 0.20f) else Color.Transparent
            val chipBorder = if (isSelected) accentColor.copy(alpha = 0.48f) else Color.Transparent
            val chipText = if (isSelected) accentColor else colors.content.copy(alpha = 0.80f)
            Box(
                modifier = Modifier
                    .background(chipBg, pillShape)
                    .border(1.dp, chipBorder, pillShape)
                    .clickable {
                        host.performHaptic(ExtensionCenterHost.HAPTIC_TICK)
                        onSelected(index)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = host.getCategoryLabel(index),
                    color = chipText,
                    style = IosTypography.subheadline,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ExtensionRowView(
    entry: ExtensionListEntry.Row,
    colors: GlassColors,
    accentColor: Color,
    onItemClick: (ExtensionItemModel) -> Unit,
    onHaptic: (Int) -> Unit,
) {
    val item = entry.item
    // Rows stay solid; only switches enable the native control-lens shader so the
    // liquid thumb keeps its refraction while scrolling. Paint the grouped card background
    // directly instead of going through Glasmio's per-row ControlLensBackground graph: that
    // graph allocates mutable state + ModifierLocal nodes per row and shows up as 7ms
    // composition/apply-change spikes whenever a new row enters the lazy viewport.
    val rowBackground = Modifier
        .fillMaxWidth()
        .extensionRowBackground(
            first = entry.first,
            last = entry.last,
            showTopSeparator = entry.showTopSeparator,
        )
    when (item.type) {
        ExtensionItemModel.TYPE_SWITCH -> {
            val switchAppearance = LocalGlassAppearance.current.copy(liquidGlassEnabled = true)
            CompositionLocalProvider(
                LocalGlassAppearance provides switchAppearance
            ) {
                GlasmioSwitchPreference(
                    modifier = rowBackground,
                    title = {
                        Text(
                            text = item.text,
                            style = IosTypography.body,
                            color = if (item.red) colors.destructive else colors.content,
                        )
                    },
                    description = item.subtext.takeIf { it.isNotEmpty() },
                    checked = item.checked,
                    onCheckedChange = { newChecked ->
                        onHaptic(
                            if (newChecked) ExtensionCenterHost.HAPTIC_TOGGLE_ON
                            else ExtensionCenterHost.HAPTIC_TOGGLE_OFF
                        )
                        onItemClick(item)
                    },
                    showTopSeparator = false,
                    rowClickable = true,
                    switchContentDescription = item.text,
                )
            }
        }
        else -> {
            ExtensionPlainRow(
                modifier = rowBackground,
                title = item.text,
                subtitle = item.subtext.takeIf { it.isNotEmpty() },
                detail = item.value.takeIf { it.isNotEmpty() },
                titleColor = when {
                    item.red -> colors.destructive
                    item.accent -> accentColor
                    else -> colors.content
                },
                onClick = {
                    onHaptic(ExtensionCenterHost.HAPTIC_TICK)
                    onItemClick(item)
                },
            )
        }
    }
}

@Composable
private fun ExtensionPlainRow(
    modifier: Modifier,
    title: String,
    subtitle: String?,
    detail: String?,
    titleColor: Color,
    onClick: () -> Unit,
) {
    val colors = LocalGlassColors.current
    val hasSubtitle = subtitle != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (hasSubtitle) Modifier else Modifier.height(52.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (hasSubtitle) Modifier.heightIn(min = 68.dp)
                    else Modifier.fillMaxHeight()
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = if (hasSubtitle) 12.dp else 0.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.fillMaxWidth(),
                    style = IosTypography.body,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        modifier = Modifier.padding(end = 8.dp),
                        style = IosTypography.subheadline,
                        color = colors.secondaryContent,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!detail.isNullOrEmpty()) {
                    Text(
                        text = detail,
                        style = IosTypography.body,
                        color = colors.secondaryContent,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .size(width = 8.dp, height = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ExtensionDisclosureChevron(colors.tertiaryContent)
                }
            }
        }
    }
}

/**
 * Draws the disclosure glyph directly. Glasmio's SfIcon composes an async glyph loader
 * (LaunchedEffect + SFSymbol) for every row, which is a measurable part of lazy-row
 * prefetch cost. Geometry and tint match the chevron.forward glyph rendered by SfIcon.
 */
@Composable
private fun ExtensionDisclosureChevron(tint: Color) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier = Modifier.requiredSize(22.dp)) {
        val strokeWidth = 2.35.dp.toPx()
        val direction = if (isRtl) -1f else 1f
        val path = Path().apply {
            moveTo(center.x - direction * 2.85.dp.toPx(), center.y - 5.95.dp.toPx())
            lineTo(center.x + direction * 3.05.dp.toPx(), center.y)
            lineTo(center.x - direction * 2.85.dp.toPx(), center.y + 5.95.dp.toPx())
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun Modifier.extensionRowBackground(
    first: Boolean,
    last: Boolean,
    showTopSeparator: Boolean,
): Modifier {
    val colors = LocalGlassColors.current
    val fill = colors.elevatedBackground.copy(
        alpha = LocalGroupedListBackgroundAlpha.current.coerceIn(0f, 1f),
    )
    val shape = remember(first, last) { ExtensionRowShape(first, last) }
    val lensFill = remember(fill) { SolidControlLensBackground(fill) }
    var result = background(fill, shape)
    if (showTopSeparator) {
        val separatorColor = colors.separator
        result = result.drawBehind {
            val inset = 20.dp.toPx()
            val y = 0f
            drawLine(
                color = separatorColor,
                start = Offset(inset, y),
                end = Offset(size.width - inset, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
    return result.modifierLocalProvider(ModifierLocalControlLensBackground) { lensFill }
}

private val ExtensionGroupedListRadius = 26.dp
private val ExtensionRegularRowHeight = 52.dp
private val ExtensionGroupedListShape = ContinuousRoundedRectangle(ExtensionGroupedListRadius)

/** Matches Glasmio's grouped-row slice outline without per-row clip/control-lens nodes. */
private class ExtensionRowShape(
    private val first: Boolean,
    private val last: Boolean,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        if (first && last) {
            return ExtensionGroupedListShape.createOutline(size, layoutDirection, density)
        }
        if (!first && !last) {
            return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        }
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Rectangle(Rect.Zero)
        }
        return with(density) {
            val groupHeight = maxOf(
                (ExtensionGroupedListRadius * 4).toPx(),
                size.height + ExtensionRegularRowHeight.toPx(),
            )
            val rowTop = if (first) 0f else groupHeight - size.height
            val outline = ExtensionGroupedListShape.createOutline(
                Size(size.width, groupHeight),
                layoutDirection,
                this,
            )
            val path = Path().apply {
                addOutline(outline)
                if (rowTop != 0f) {
                    translate(Offset(0f, -rowTop))
                }
            }
            Outline.Generic(path)
        }
    }
}

/**
 * Constant row-fill source for the thumb lens of switches inside the solid grouped list.
 * Glasmio's per-row ControlLensBackground also paints a constant fill here, but carries
 * measurable state, coordinate tracking and ModifierLocal consumer chains per row.
 */
private class SolidControlLensBackground(
    private val fill: Color,
) : ControlLensPaintedBackground {
    override val container: Backdrop? = null
    override val isCoordinatesDependent: Boolean = false
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        drawRect(fill)
    }
}

@Composable
private fun AmbientBackdrop(dark: Boolean) {
    // The page layer is re-recorded on every scroll frame, so keep the backdrop as one cheap
    // bitmap blit instead of rebuilding six full-screen gradient shaders per frame.
    val backdrop = remember(dark) { createAmbientBackdropBitmap(dark) }
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawImage(
            image = backdrop,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        )
    }
}

private fun createAmbientBackdropBitmap(dark: Boolean, width: Int = 360, height: Int = 800): ImageBitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val w = width.toFloat()
    val h = height.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    if (dark) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF111E33.toInt(), 0xFF0B1220.toInt(), 0xFF07090E.toInt()),
            floatArrayOf(0f, 0.32f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        drawAmbientGlow(canvas, paint, 0x992563EB.toInt(), w * 0.08f, h * 0.09f, w * 0.86f)
        drawAmbientGlow(canvas, paint, 0x807C3AED.toInt(), w * 0.96f, h * 0.13f, w * 0.74f)
        drawAmbientGlow(canvas, paint, 0x590EA5E9.toInt(), w * 0.18f, h * 0.55f, w * 0.62f)
        drawAmbientGlow(canvas, paint, 0x4714B8A6.toInt(), w * 0.92f, h * 0.82f, w * 0.72f)
        drawAmbientGlow(canvas, paint, 0x405F6BFF.toInt(), w * 0.50f, h * 0.30f, w * 0.55f)
    } else {
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFFE3EFFF.toInt(), 0xFFEEF3FA.toInt(), 0xFFF7F8FB.toInt()),
            floatArrayOf(0f, 0.34f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        drawAmbientGlow(canvas, paint, 0x9989C2FF.toInt(), w * 0.08f, h * 0.08f, w * 0.86f)
        drawAmbientGlow(canvas, paint, 0x80B9A7FF.toInt(), w * 0.96f, h * 0.14f, w * 0.72f)
        drawAmbientGlow(canvas, paint, 0x6699F6E4.toInt(), w * 0.16f, h * 0.56f, w * 0.62f)
        drawAmbientGlow(canvas, paint, 0x59FDE68A.toInt(), w * 0.94f, h * 0.84f, w * 0.68f)
        drawAmbientGlow(canvas, paint, 0x4D7DD3FC.toInt(), w * 0.52f, h * 0.30f, w * 0.55f)
    }
    return bitmap.asImageBitmap()
}

private fun drawAmbientGlow(
    canvas: android.graphics.Canvas,
    paint: Paint,
    color: Int,
    centerX: Float,
    centerY: Float,
    radius: Float,
) {
    paint.shader = RadialGradient(
        centerX, centerY, radius,
        intArrayOf(color, color and 0x00FFFFFF),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(centerX, centerY, radius, paint)
}

private sealed interface ExtensionListEntry {
    val key: String
    val contentType: String

    data class Gap(override val key: String) : ExtensionListEntry {
        override val contentType: String get() = "gap"
    }

    data class Header(override val key: String, val text: String) : ExtensionListEntry {
        override val contentType: String get() = "header"
    }

    data class Row(
        override val key: String,
        val item: ExtensionItemModel,
        val first: Boolean,
        val last: Boolean,
        val showTopSeparator: Boolean,
    ) : ExtensionListEntry {
        override val contentType: String
            get() = if (item.type == ExtensionItemModel.TYPE_SWITCH) "row_switch" else "row"
    }

    data class Footer(override val key: String, val text: String) : ExtensionListEntry {
        override val contentType: String get() = "footer"
    }
}

private fun flattenExtensionSections(sections: List<ExtensionSection>): List<ExtensionListEntry> =
    buildList {
        sections.forEachIndexed { sectionIndex, section ->
            if (sectionIndex > 0) {
                add(ExtensionListEntry.Gap("gap_${section.key}"))
            }
            if (section.header.isNotEmpty()) {
                add(ExtensionListEntry.Header("${section.key}_header", section.header))
            }
            section.rows.forEachIndexed { rowIndex, item ->
                add(
                    ExtensionListEntry.Row(
                        key = "${section.key}_row_${rowIndex}_${item.id}",
                        item = item,
                        first = rowIndex == 0,
                        last = rowIndex == section.rows.lastIndex,
                        showTopSeparator = rowIndex > 0,
                    )
                )
            }
            if (section.footer.isNotEmpty()) {
                add(ExtensionListEntry.Footer("${section.key}_footer", section.footer))
            }
        }
    }

private data class ExtensionSection(
    val key: String,
    val header: String,
    val rows: List<ExtensionItemModel>,
    val footer: String,
)

private fun groupExtensionModels(models: List<ExtensionItemModel>): List<ExtensionSection> {
    val result = mutableListOf<ExtensionSection>()
    var header = ""
    var footer = ""
    val rows = mutableListOf<ExtensionItemModel>()
    var sectionIndex = 0

    fun flush() {
        if (header.isNotEmpty() || rows.isNotEmpty() || footer.isNotEmpty()) {
            val anchorId = rows.firstOrNull()?.id ?: 0
            val key = "sec_${sectionIndex}_${anchorId}_${header.hashCode()}"
            result.add(ExtensionSection(key, header, rows.toList(), footer))
            sectionIndex++
            header = ""
            footer = ""
            rows.clear()
        }
    }

    for (item in models) {
        when (item.type) {
            ExtensionItemModel.TYPE_HEADER -> {
                flush()
                header = item.text
            }
            ExtensionItemModel.TYPE_SHADOW -> {
                if (item.text.isNotEmpty()) {
                    footer = if (footer.isEmpty()) item.text else "$footer\n${item.text}"
                }
            }
            else -> rows.add(item)
        }
    }
    flush()
    return result
}