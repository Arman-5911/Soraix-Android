package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.ThemeMode

/**
 * Computes theme-coherent iOS Liquid Glass fill & specular rim colors so every theme
 * (especially Japanese Dark · 黒, Glass, and Pearl) shares the same physical optical polish.
 */
@Composable
fun liquidGlassBrush(
    highlighted: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    alphaScale: Float = 1f,
): Brush {
    val themeMode = LocalThemeMode.current
    val topAlpha = when (themeMode) {
        ThemeMode.JAPANESE_DARK -> if (highlighted) 0.24f else 0.78f
        ThemeMode.GLASS, ThemeMode.PEARL -> if (highlighted) 0.28f else 0.72f
        ThemeMode.DARK, ThemeMode.DIM -> if (highlighted) 0.24f else 0.84f
    } * alphaScale
    val bottomAlpha = when (themeMode) {
        ThemeMode.JAPANESE_DARK -> if (highlighted) 0.10f else 0.90f
        ThemeMode.GLASS, ThemeMode.PEARL -> if (highlighted) 0.12f else 0.84f
        ThemeMode.DARK, ThemeMode.DIM -> if (highlighted) 0.10f else 0.92f
    } * alphaScale

    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceLowest = MaterialTheme.colorScheme.surfaceContainerLowest
    return remember(highlighted, accent, alphaScale, themeMode, surfaceHigh, surfaceLowest) {
        if (highlighted) {
            Brush.verticalGradient(
                colors = listOf(
                    accent.copy(alpha = topAlpha.coerceIn(0f, 1f)),
                    surfaceHigh.copy(alpha = 0.86f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    surfaceHigh.copy(alpha = topAlpha.coerceIn(0f, 1f)),
                    surfaceLowest.copy(alpha = bottomAlpha.coerceIn(0f, 1f)),
                ),
            )
        }
    }
}

/**
 * Specular optical rim + subtle upper crystal sheen matching iOS Liquid Glass surfaces.
 */
fun Modifier.liquidGlassRim(
    cornerRadius: Dp,
    rimHighlightColor: Color = Color.White,
    highlighted: Boolean = false,
    accent: Color = Color.Transparent,
    strokeWidth: Dp = 0.85.dp,
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val strokePx = strokeWidth.toPx()
    val half = strokePx / 2f
    val outerCorner = CornerRadius(radiusPx, radiusPx)
    val innerCorner = CornerRadius(
        (radiusPx - half).coerceAtLeast(0f),
        (radiusPx - half).coerceAtLeast(0f),
    )
    val sheenBrush = Brush.verticalGradient(
        0.0f to rimHighlightColor.copy(alpha = if (highlighted) 0.14f else 0.08f),
        0.42f to Color.Transparent,
        1.0f to Color.Transparent,
    )
    val rimColors = if (highlighted && accent != Color.Transparent) {
        listOf(
            rimHighlightColor.copy(alpha = 0.42f),
            accent.copy(alpha = 0.55f),
            accent.copy(alpha = 0.25f),
        )
    } else {
        listOf(
            rimHighlightColor.copy(alpha = 0.26f),
            rimHighlightColor.copy(alpha = 0.07f),
            rimHighlightColor.copy(alpha = 0.14f),
        )
    }
    val rimBrush = Brush.linearGradient(
        colors = rimColors,
        start = Offset.Zero,
        end = Offset(size.width * 0.4f, size.height),
    )
    val strokeSize = Size(
        (size.width - strokePx).coerceAtLeast(0f),
        (size.height - strokePx).coerceAtLeast(0f),
    )
    val rimStyle = Stroke(width = strokePx)

    onDrawBehind {
        drawRoundRect(
            brush = sheenBrush,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = outerCorner,
        )
        drawRoundRect(
            brush = rimBrush,
            topLeft = Offset(half, half),
            size = strokeSize,
            cornerRadius = innerCorner,
            style = rimStyle,
        )
    }
}

/**
 * Translucent iOS Liquid Glass card/container with optical rim lighting and layered depth.
 */
@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    highlighted: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    shadowElevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val rimBase = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = if (highlighted) accent.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.55f),
                spotColor = if (highlighted) accent.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(liquidGlassBrush(highlighted = highlighted, accent = accent))
            .liquidGlassRim(
                cornerRadius = cornerRadius,
                rimHighlightColor = rimBase,
                highlighted = highlighted,
                accent = accent,
            ),
        content = content,
    )
}

/**
 * Tactile iOS Liquid Glass Icon Orb with a full 48.dp accessible hit target and 38.dp specular bezel.
 */
@Composable
fun LiquidGlassIconOrb(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    active: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    orbSize: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    shape: Shape = CircleShape,
    cornerRadius: Dp = 19.dp,
    darkOverlayBackdrop: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgBrush = if (darkOverlayBackdrop) {
        remember {
            Brush.verticalGradient(
                listOf(
                    Color(0xB8181822),
                    Color(0xCC0A0A10),
                ),
            )
        }
    } else {
        liquidGlassBrush(highlighted = active, accent = accent)
    }
    val rimColor = if (darkOverlayBackdrop) Color.White else MaterialTheme.colorScheme.onBackground
    val resolvedTint by animateColorAsState(
        targetValue = if (active) accent else tint,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orb_tint",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize)
                .clip(shape)
                .background(bgBrush)
                .liquidGlassRim(
                    cornerRadius = cornerRadius,
                    rimHighlightColor = rimColor,
                    highlighted = active,
                    accent = accent,
                    strokeWidth = 0.85.dp,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Interactive Liquid Glass pill chip / link button with specular rim lighting and 48.dp min target height.
 */
@Composable
fun LiquidGlassPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    cornerRadius: Dp = 999.dp,
    accent: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
) {
    val shape = RoundedCornerShape(cornerRadius)
    val themeMode = LocalThemeMode.current
    val resolvedRadius = if (themeMode == ThemeMode.JAPANESE_DARK && cornerRadius > 24.dp) 10.dp else cornerRadius
    val resolvedShape = RoundedCornerShape(resolvedRadius)
    val rimColor = MaterialTheme.colorScheme.onBackground
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_text",
    )

    Surface(
        shape = resolvedShape,
        color = Color.Transparent,
        border = null,
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(resolvedShape)
            .background(liquidGlassBrush(highlighted = selected, accent = accent))
            .liquidGlassRim(
                cornerRadius = resolvedRadius,
                rimHighlightColor = rimColor,
                highlighted = selected,
                accent = accent,
                strokeWidth = if (selected) 1.dp else 0.8.dp,
            ),
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.1.sp,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * iOS-style Segmented Control with a spring-animated floating Liquid Glass selection lens.
 */
@Composable
fun <T> LiquidGlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
) {
    if (options.isEmpty()) return
    val themeMode = LocalThemeMode.current
    val outerCorner = if (themeMode == ThemeMode.JAPANESE_DARK) 12.dp else 22.dp
    val thumbCorner = if (themeMode == ThemeMode.JAPANESE_DARK) 9.dp else 18.dp
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val accent = MaterialTheme.colorScheme.primary
    val rimColor = MaterialTheme.colorScheme.onBackground

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(outerCorner))
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.90f),
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.80f),
                    ),
                ),
            )
            .liquidGlassRim(
                cornerRadius = outerCorner,
                rimHighlightColor = rimColor,
                highlighted = false,
                strokeWidth = 0.8.dp,
            )
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "segmented_thumb_offset",
        )

        // Sliding liquid glass lens thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(thumbCorner),
                    ambientColor = accent.copy(alpha = 0.35f),
                    spotColor = accent.copy(alpha = 0.40f),
                )
                .clip(RoundedCornerShape(thumbCorner))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.94f),
                            accent.copy(alpha = 0.76f),
                        ),
                    ),
                )
                .liquidGlassRim(
                    cornerRadius = thumbCorner,
                    rimHighlightColor = Color.White,
                    highlighted = true,
                    accent = accent,
                    strokeWidth = 0.9.dp,
                ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (item, label) ->
                val isSelected = item == selected
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "segment_label_color",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(thumbCorner))
                        .clickable { onSelect(item) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}
