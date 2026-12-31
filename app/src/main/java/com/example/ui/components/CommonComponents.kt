package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Dimension
import com.example.R
import com.example.data.model.MediaItem
import com.example.data.model.TitleLanguage
import com.example.ui.AppIconManager
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.RatingAmber
import com.example.ui.theme.ThemeMode

private val BadgePillBrush = Brush.verticalGradient(
    listOf(Color(0xB8181A24), Color(0xCC090B12)),
)
private val RatingPillBrush = Brush.verticalGradient(
    listOf(Color(0xB8181A24), Color(0xD608090F)),
)

@Composable
fun rememberSizedImageRequest(
    data: Any?,
    width: Dp,
    height: Dp? = null,
    allowHardware: Boolean = true,
    crossfadeMs: Int = 150,
): Any? {
    if (data == null) return null
    val context = LocalContext.current
    val density = LocalDensity.current
    val widthPx = with(density) { width.roundToPx().coerceAtLeast(1) }
    val heightPx = height?.let { with(density) { it.roundToPx().coerceAtLeast(1) } }
    return remember(context, data, widthPx, heightPx, allowHardware, crossfadeMs) {
        ImageRequest.Builder(context)
            .data(data)
            .apply {
                if (heightPx != null) {
                    size(widthPx, heightPx)
                } else {
                    size(coil.size.Size(Dimension(widthPx), Dimension.Undefined))
                }
            }
            .allowHardware(allowHardware)
            .crossfade(crossfadeMs)
            .build()
    }
}

@Composable
fun SoraiXWordmark(modifier: Modifier = Modifier) {
    val isJapaneseDark = LocalThemeMode.current == ThemeMode.JAPANESE_DARK
    val activeIconVariant by AppIconManager.activeVariant.collectAsStateWithLifecycle()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isJapaneseDark) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .shadow(6.dp, RoundedCornerShape(7.dp), spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(7.dp))
                    .background(liquidGlassBrush(highlighted = true, accent = MaterialTheme.colorScheme.primary))
                    .liquidGlassRim(
                        cornerRadius = 7.dp,
                        rimHighlightColor = Color.White,
                        highlighted = true,
                        accent = MaterialTheme.colorScheme.primary,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                NoirHankoSeal(
                    modifier = Modifier.size(22.dp),
                    sealColor = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            Image(
                painter = painterResource(activeIconVariant.previewRes),
                contentDescription = "SoraiX logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(32.dp),
            )
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isJapaneseDark) {
                    Text(
                        text = "ソライ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "X",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary),
                    ) {
                        Text(
                            text = "黒 NOIR",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Text(
                        text = "Sorai",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "X",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "ソライX",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val isJapaneseDark = LocalThemeMode.current == ThemeMode.JAPANESE_DARK
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(if (isJapaneseDark) RoundedCornerShape(1.dp) else CircleShape)
                        .background(
                            if (isJapaneseDark) {
                                Brush.verticalGradient(listOf(accent, accent))
                            } else {
                                Brush.verticalGradient(listOf(accent, secondary))
                            },
                        ),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 11.dp),
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            LiquidGlassPill(
                label = actionLabel,
                selected = false,
                onClick = onActionClick,
                trailingIcon = Icons.Rounded.ChevronRight,
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItem,
    language: TitleLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = 136.dp,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_soraix_hero)
    } else {
        null
    }
    val themeMode = LocalThemeMode.current
    val corner = when (themeMode) {
        ThemeMode.JAPANESE_DARK -> 12.dp
        ThemeMode.GLASS, ThemeMode.PEARL -> 20.dp
        ThemeMode.DARK, ThemeMode.DIM -> 16.dp
    }
    val widthModifier = if (cardWidth != null) Modifier.width(cardWidth) else Modifier.fillMaxWidth()
    val targetDecodeWidth = cardWidth ?: 168.dp
    val imageModel = rememberSizedImageRequest(
        data = item.coverUrl,
        width = targetDecodeWidth,
        height = targetDecodeWidth / 0.70f,
    )
    Column(
        modifier = modifier
            .then(widthModifier)
            .clip(RoundedCornerShape(corner))
            .clickable(onClick = onClick),
    ) {
        var isImageLoading by remember(item.coverUrl) {
            mutableStateOf(!item.coverUrl.isNullOrBlank())
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(corner),
                    ambientColor = Color.Black.copy(alpha = 0.6f),
                    spotColor = Color.Black.copy(alpha = 0.7f),
                )
                .clip(RoundedCornerShape(corner))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            if (isImageLoading && !LocalInspectionMode.current) {
                ShimmerBox(
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = corner,
                )
            }
            AsyncImage(
                model = imageModel,
                contentDescription = item.displayTitle(language),
                placeholder = previewPainter,
                error = previewPainter,
                onLoading = { isImageLoading = true },
                onSuccess = { isImageLoading = false },
                onError = { isImageLoading = false },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Single cached draw pass for top scrim + bottom vignette + specular liquid-glass bezel
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val topHeight = 58.dp.toPx().coerceAtMost(size.height)
                        val bottomHeight = 52.dp.toPx().coerceAtMost(size.height)
                        val bottomTop = (size.height - bottomHeight).coerceAtLeast(0f)
                        val topScrimBrush = Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                            startY = 0f,
                            endY = topHeight,
                        )
                        val bottomScrimBrush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                            startY = bottomTop,
                            endY = size.height,
                        )
                        val sheenBrush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.08f),
                            0.42f to Color.Transparent,
                            1.0f to Color.Transparent,
                        )
                        val rimBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.07f),
                                Color.White.copy(alpha = 0.14f),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width * 0.4f, size.height),
                        )
                        val radiusPx = corner.toPx()
                        val strokePx = 0.9.dp.toPx()
                        val half = strokePx / 2f
                        val outerCorner = CornerRadius(radiusPx, radiusPx)
                        val innerCorner = CornerRadius(
                            (radiusPx - half).coerceAtLeast(0f),
                            (radiusPx - half).coerceAtLeast(0f),
                        )
                        val strokeSize = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f),
                        )
                        val rimStyle = Stroke(width = strokePx)
                        onDrawBehind {
                            drawRect(brush = topScrimBrush, size = Size(size.width, topHeight))
                            drawRect(
                                brush = bottomScrimBrush,
                                topLeft = Offset(0f, bottomTop),
                                size = Size(size.width, bottomHeight),
                            )
                            drawRoundRect(brush = sheenBrush, cornerRadius = outerCorner)
                            drawRoundRect(
                                brush = rimBrush,
                                topLeft = Offset(half, half),
                                size = strokeSize,
                                cornerRadius = innerCorner,
                                style = rimStyle,
                            )
                        }
                    },
            )
            // Frosted Glass Content type pill (top left)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BadgePillBrush)
                    .liquidGlassRim(cornerRadius = 8.dp, rimHighlightColor = Color.White, strokeWidth = 0.65.dp),
            ) {
                Text(
                    text = item.contentTypeLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = Color(0xFFF3F6FC),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            // Frosted Glass Rating badge (bottom left)
            item.formattedScore?.let { score ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RatingPillBrush)
                        .liquidGlassRim(cornerRadius = 8.dp, rimHighlightColor = Color.White, strokeWidth = 0.65.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = RatingAmber,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = score,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = Color.White,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.displayTitle(language),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        if (item.shortMeta.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.shortMeta,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
fun RatingPill(score: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = RatingAmber.copy(alpha = 0.14f),
        border = BorderStroke(0.6.dp, RatingAmber.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = RatingAmber,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = score,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = RatingAmber,
            )
        }
    }
}

@Composable
fun OfflineBanner(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.offline_banner),
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_soraix_empty)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_soraix_empty,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(210.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Connection Interrupted",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_retry))
        }
    }
}

@Composable
fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_translate",
    )
    val base = MaterialTheme.colorScheme.surfaceContainer
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 300f, 0f),
        end = Offset(translate, 220f),
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val transition = rememberInfiniteTransition(label = "shimmer_box")
    val progressState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_progress",
    )
    val base = MaterialTheme.colorScheme.surfaceContainer
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest

    Spacer(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .drawWithCache {
                val bandWidth = (size.width * 0.68f).coerceAtLeast(180f)
                val highlightBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        highlight.copy(alpha = 0.85f),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(bandWidth, size.height * 0.35f),
                )
                val travel = size.width + bandWidth * 2f
                onDrawBehind {
                    drawRect(color = base)
                    val offsetX = -bandWidth + progressState.value * travel
                    clipRect {
                        withTransform({ translate(left = offsetX) }) {
                            drawRect(
                                brush = highlightBrush,
                                topLeft = Offset.Zero,
                                size = Size(bandWidth, size.height),
                            )
                        }
                    }
                }
            },
    )
}
