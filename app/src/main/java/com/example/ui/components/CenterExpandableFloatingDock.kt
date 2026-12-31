package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Scrollable bottom clearance provided by SoraiXApp when the floating dock overlays content
 * edge-to-edge, ensuring screens don't leave dead empty bands around the dock while still letting
 * the final list/grid item scroll cleanly above the Home button.
 */
val LocalFloatingDockBottomClearance = compositionLocalOf { 0.dp }

private val PrismCyan = Color(0xFF38BDF8)
private val PrismIndigo = Color(0xFF818CF8)
private val PrismMagenta = Color(0xFFF472B6)
private val PrismAmber = Color(0xFFFBBF24)
private val PrismMint = Color(0xFF34D399)

private val DockBaseGlassBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xD6151C2C),
        Color(0xE8090D16),
    ),
)
private val HomeOrbInactiveBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x881A2236),
        Color(0xAA0C101C),
    ),
)
private val HomeOrbActiveBrush = Brush.linearGradient(
    colors = listOf(
        PrismCyan.copy(alpha = 0.44f),
        PrismIndigo.copy(alpha = 0.36f),
        PrismMagenta.copy(alpha = 0.34f),
    ),
)
private val HomeIndicatorBrush = Brush.horizontalGradient(
    listOf(PrismCyan, PrismMagenta, PrismAmber),
)

enum class FloatingDockAction(
    val tag: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val prismTint: Color,
) {
    SEARCH(
        tag = "search",
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search,
        prismTint = PrismCyan,
    ),
    EXPLORE(
        tag = "explore",
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        prismTint = PrismMint,
    ),
    HOME(
        tag = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        prismTint = PrismIndigo,
    ),
    LIBRARY(
        tag = "library",
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        prismTint = PrismMagenta,
    ),
    PROFILE(
        tag = "profile",
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        prismTint = PrismAmber,
    ),
}

/**
 * Compact, zero-dead-space Center-Expandable Glassmorphism Floating Navigation Dock.
 *
 * Floats directly over full-bleed screen content with a frosted backdrop blur, glossy upper
 * specular accents, subtle vibrant rainbow rim lighting, and spring physics. Starts as a single
 * compact circular Home button and expands horizontally outward with staggered wing reveals while
 * keeping Home pixel-for-pixel horizontally centered on every animation frame.
 */
@Composable
fun CenterExpandableFloatingDock(
    isExpanded: Boolean,
    activeAction: FloatingDockAction,
    onHomeClick: () -> Unit,
    onActionClick: (FloatingDockAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val dockHeight = 56.dp
    val collapsedSize = 56.dp
    val horizontalInset = 4.dp
    val centerSlotSize = 48.dp

    val innerReveal = remember { Animatable(if (isExpanded) 1f else 0f) }
    val outerReveal = remember { Animatable(if (isExpanded) 1f else 0f) }

    LaunchedEffect(isExpanded) {
        coroutineScope {
            if (isExpanded) {
                launch {
                    delay(40L)
                    innerReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.68f,
                            stiffness = 390f,
                        ),
                    )
                }
                launch {
                    delay(95L)
                    outerReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.66f,
                            stiffness = 360f,
                        ),
                    )
                }
            } else {
                launch {
                    outerReveal.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 560f,
                        ),
                    )
                }
                launch {
                    delay(30L)
                    innerReveal.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = 500f,
                        ),
                    )
                }
            }
        }
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = 380f,
        ),
        label = "dock_expand_progress",
    )

    val showSideItems = isExpanded || innerReveal.value > 0.02f || outerReveal.value > 0.02f

    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    ) {
        val targetExpandedWidth = maxWidth.coerceAtMost(344.dp).coerceAtLeast(collapsedSize)
        val dockWidth by animateDpAsState(
            targetValue = if (isExpanded) targetExpandedWidth else collapsedSize,
            animationSpec = spring(
                dampingRatio = if (isExpanded) 0.70f else 0.84f,
                stiffness = if (isExpanded) 360f else 440f,
            ),
            label = "dock_pill_width",
        )
        val shadowElevation by animateDpAsState(
            targetValue = if (isExpanded) 20.dp else 14.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "dock_shadow_elevation",
        )

        val pillShape = RoundedCornerShape(999.dp)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(dockWidth)
                .height(dockHeight)
                .shadow(
                    elevation = shadowElevation,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = activeAction.prismTint.copy(alpha = 0.34f + 0.10f * expandProgress),
                )
                .clip(pillShape)
                .testTag("dock_pill_container"),
        ) {
            // Layer 1: Frosted translucent glass + soft rainbow ambient glow (blurred on API 31+)
            val blurEffect = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    RenderEffect
                        .createBlurEffect(26f, 26f, Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                } else {
                    null
                }
            }
            val rainbowTintBrush = remember(expandProgress > 0.02f) {
                Brush.horizontalGradient(
                    colors = listOf(
                        PrismCyan.copy(alpha = 0.14f),
                        PrismIndigo.copy(alpha = 0.18f),
                        PrismMagenta.copy(alpha = 0.14f),
                        PrismAmber.copy(alpha = 0.12f),
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (blurEffect != null) {
                            Modifier.graphicsLayer { renderEffect = blurEffect }
                        } else {
                            Modifier
                        },
                    )
                    .background(DockBaseGlassBrush)
                    .drawWithCache {
                        onDrawBehind {
                            drawRect(
                                brush = rainbowTintBrush,
                                alpha = (0.35f + 0.65f * expandProgress).coerceIn(0f, 1f),
                            )
                        }
                    },
            )

            // Layer 2: Glossy crystal upper reflection + crisp prismatic rainbow glass rim
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val r = size.height / 2f
                        val outerCorner = CornerRadius(r, r)
                        val strokePx = 1.1.dp.toPx()
                        val half = strokePx / 2f
                        val innerCorner = CornerRadius(
                            (r - half).coerceAtLeast(0f),
                            (r - half).coerceAtLeast(0f),
                        )
                        val strokeSize = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f),
                        )
                        val sheenBrush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.24f),
                            0.36f to Color.White.copy(alpha = 0.05f),
                            1.0f to Color.Transparent,
                        )
                        val rimBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f),
                                PrismCyan.copy(alpha = 0.62f),
                                PrismIndigo.copy(alpha = 0.56f),
                                PrismMagenta.copy(alpha = 0.62f),
                                PrismAmber.copy(alpha = 0.54f),
                                PrismMint.copy(alpha = 0.58f),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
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
                    },
            )

            // Layer 3: Symmetric Row locking CenterHomeOrb horizontally at the exact center
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalInset),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds(),
                ) {
                    if (showSideItems) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            DockWingItem(
                                action = FloatingDockAction.SEARCH,
                                active = activeAction == FloatingDockAction.SEARCH,
                                revealProgress = outerReveal.value,
                                inwardSlideDp = 24f,
                                enabled = isExpanded && outerReveal.value > 0.2f,
                                onClick = { onActionClick(FloatingDockAction.SEARCH) },
                            )
                            DockWingItem(
                                action = FloatingDockAction.EXPLORE,
                                active = activeAction == FloatingDockAction.EXPLORE,
                                revealProgress = innerReveal.value,
                                inwardSlideDp = 14f,
                                enabled = isExpanded && innerReveal.value > 0.2f,
                                onClick = { onActionClick(FloatingDockAction.EXPLORE) },
                            )
                        }
                    }
                }

                CenterHomeOrb(
                    isExpanded = isExpanded,
                    isHomeActive = activeAction == FloatingDockAction.HOME,
                    accent = accent,
                    size = centerSlotSize,
                    onClick = onHomeClick,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds(),
                ) {
                    if (showSideItems) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            DockWingItem(
                                action = FloatingDockAction.LIBRARY,
                                active = activeAction == FloatingDockAction.LIBRARY,
                                revealProgress = innerReveal.value,
                                inwardSlideDp = -14f,
                                enabled = isExpanded && innerReveal.value > 0.2f,
                                onClick = { onActionClick(FloatingDockAction.LIBRARY) },
                            )
                            DockWingItem(
                                action = FloatingDockAction.PROFILE,
                                active = activeAction == FloatingDockAction.PROFILE,
                                revealProgress = outerReveal.value,
                                inwardSlideDp = -24f,
                                enabled = isExpanded && outerReveal.value > 0.2f,
                                onClick = { onActionClick(FloatingDockAction.PROFILE) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterHomeOrb(
    isExpanded: Boolean,
    isHomeActive: Boolean,
    accent: Color,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val label = stringResource(FloatingDockAction.HOME.labelRes)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHoveredInteraction by interactionSource.collectIsHoveredAsState()
    var isPointerHovered by remember { mutableStateOf(false) }
    val isHovered = isHoveredInteraction || isPointerHovered

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isHovered -> 1.09f
            isHomeActive && !isExpanded -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = 0.60f,
            stiffness = 440f,
        ),
        label = "home_orb_scale",
    )

    val iconColor by animateColorAsState(
        targetValue = when {
            isHomeActive || !isExpanded -> Color.White
            isHovered -> Color(0xFFF0F7FF)
            else -> Color(0xFFD0DCF0)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "home_icon_color",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverable(interactionSource)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isPointerHovered = true
                            PointerEventType.Exit -> isPointerHovered = false
                        }
                    }
                }
            }
            .shadow(
                elevation = if (isHomeActive) 10.dp else 4.dp,
                shape = CircleShape,
                ambientColor = PrismIndigo.copy(alpha = 0.40f),
                spotColor = PrismCyan.copy(alpha = 0.45f),
            )
            .clip(CircleShape)
            .background(if (isHomeActive || !isExpanded) HomeOrbActiveBrush else HomeOrbInactiveBrush)
            .drawWithCache {
                val activeGloss = isHomeActive || !isExpanded
                val sheenBrush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (activeGloss) 0.42f else 0.18f),
                    0.48f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.20f),
                )
                val strokePx = if (isHomeActive || isHovered) 1.15.dp.toPx() else 0.85.dp.toPx()
                val rimBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.80f),
                        PrismCyan.copy(alpha = 0.72f),
                        PrismMagenta.copy(alpha = 0.65f),
                        PrismAmber.copy(alpha = 0.62f),
                    ),
                )
                val radius = (this.size.minDimension - strokePx) / 2f
                val strokeStyle = Stroke(width = strokePx)
                onDrawBehind {
                    drawCircle(brush = sheenBrush)
                    drawCircle(
                        brush = rimBrush,
                        radius = radius,
                        style = strokeStyle,
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accent),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                selected = isHomeActive
            }
            .testTag("nav_home"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (isHomeActive || !isExpanded) {
                    FloatingDockAction.HOME.selectedIcon
                } else {
                    FloatingDockAction.HOME.unselectedIcon
                },
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
            AnimatedVisibility(
                visible = isHomeActive && isExpanded,
                enter = fadeIn() + scaleIn(initialScale = 0.4f),
                exit = fadeOut() + scaleOut(targetScale = 0.4f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HomeIndicatorBrush),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockWingItem(
    action: FloatingDockAction,
    active: Boolean,
    revealProgress: Float,
    inwardSlideDp: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(action.labelRes)
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHoveredInteraction by interactionSource.collectIsHoveredAsState()
    var isPointerHovered by remember { mutableStateOf(false) }
    val isHovered = isHoveredInteraction || isPointerHovered

    val interactiveScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            isHovered -> 1.14f
            active -> 1.06f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 440f,
        ),
        label = "wing_hover_scale_${action.tag}",
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            active -> Color.White
            isHovered -> Color(0xFFF0F7FF)
            else -> Color(0xFFAAB8D0)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wing_tint_${action.tag}",
    )

    val clampedProgress = revealProgress.coerceIn(0f, 1f)
    val revealScale = 0.46f + 0.54f * clampedProgress
    val slideOffsetPx = with(density) { (1f - clampedProgress) * inwardSlideDp.dp.toPx() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .graphicsLayer {
                alpha = clampedProgress
                scaleX = revealScale * interactiveScale
                scaleY = revealScale * interactiveScale
                translationX = slideOffsetPx
            }
            .hoverable(interactionSource)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isPointerHovered = true
                            PointerEventType.Exit -> isPointerHovered = false
                        }
                    }
                }
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = action.prismTint),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                selected = active
            }
            .testTag("nav_${action.tag}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(
                    when {
                        active -> Modifier
                            .drawWithCache {
                                val bgBrush = Brush.linearGradient(
                                    colors = listOf(
                                        action.prismTint.copy(alpha = 0.42f),
                                        PrismIndigo.copy(alpha = 0.24f),
                                    ),
                                )
                                val glossBrush = Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = 0.34f),
                                    0.5f to Color.Transparent,
                                )
                                val strokePx = 0.95.dp.toPx()
                                val rimBrush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        action.prismTint.copy(alpha = 0.75f),
                                    ),
                                )
                                val radius = (this.size.minDimension - strokePx) / 2f
                                val strokeStyle = Stroke(width = strokePx)
                                onDrawBehind {
                                    drawRect(brush = bgBrush)
                                    drawCircle(brush = glossBrush)
                                    drawCircle(
                                        brush = rimBrush,
                                        radius = radius,
                                        style = strokeStyle,
                                    )
                                }
                            }

                        isHovered -> Modifier
                            .background(Color.White.copy(alpha = 0.12f))
                            .liquidGlassRim(
                                cornerRadius = 20.dp,
                                rimHighlightColor = Color.White,
                                highlighted = false,
                                strokeWidth = 0.7.dp,
                            )

                        else -> Modifier
                    },
                ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (active) action.selectedIcon else action.unselectedIcon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
                AnimatedVisibility(
                    visible = active,
                    enter = fadeIn() + scaleIn(initialScale = 0.4f),
                    exit = fadeOut() + scaleOut(targetScale = 0.4f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(11.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.White, action.prismTint),
                                    ),
                                ),
                        )
                    }
                }
            }
        }
    }
}
