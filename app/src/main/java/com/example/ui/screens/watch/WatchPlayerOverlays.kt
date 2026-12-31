package com.example.ui.screens.watch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubtitleStyle
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.liquidGlassRim
import kotlin.math.abs

enum class GestureHudType {
    BRIGHTNESS,
    VOLUME,
    SEEK,
}

data class GestureHudState(
    val type: GestureHudType,
    val fraction: Float = 0f,
    val seekTargetMs: Long = 0L,
    val seekDeltaMs: Long = 0L,
)

fun formatPlaybackTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Composable
fun GestureHudPill(
    state: GestureHudState?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        state ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .shadow(14.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xDA1B1E2C), Color(0xEB090B12)),
                    ),
                )
                .liquidGlassRim(
                    cornerRadius = 20.dp,
                    rimHighlightColor = Color.White,
                    highlighted = true,
                    accent = MaterialTheme.colorScheme.primary,
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            when (state.type) {
                GestureHudType.BRIGHTNESS, GestureHudType.VOLUME -> {
                    val isBrightness = state.type == GestureHudType.BRIGHTNESS
                    val pct = (state.fraction.coerceIn(0f, 1f) * 100).toInt()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = when {
                                isBrightness -> Icons.Rounded.Brightness6
                                pct == 0 -> Icons.Rounded.VolumeOff
                                else -> Icons.Rounded.VolumeUp
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        LinearProgressIndicator(
                            progress = { state.fraction.coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .width(104.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }
                GestureHudType.SEEK -> {
                    val deltaSec = (state.seekDeltaMs / 1000L).toInt()
                    val deltaSign = if (deltaSec >= 0) "+" else "-"
                    val deltaFormatted = "$deltaSign${formatPlaybackTime(abs(state.seekDeltaMs))}"
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatPlaybackTime(state.seekTargetMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = deltaFormatted,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoubleTapSeekRipple(
    isForward: Boolean,
    visible: Boolean,
    seconds: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 1.08f),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x880B0D14))
                .liquidGlassRim(
                    cornerRadius = 999.dp,
                    rimHighlightColor = Color.White,
                    strokeWidth = 0.75.dp,
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isForward) "+${seconds}s" else "-${seconds}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun SkipSegmentPill(
    label: String,
    countdownSec: Int?,
    countdownFraction: Float,
    onSkipNow: () -> Unit,
    onCancelAutoSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xDC222533), Color(0xEE0A0C12)),
                ),
            )
            .liquidGlassRim(
                cornerRadius = 999.dp,
                rimHighlightColor = Color.White,
                highlighted = true,
                accent = MaterialTheme.colorScheme.primary,
            ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onSkipNow)
                    .padding(
                        start = 16.dp,
                        end = if (countdownSec != null) 4.dp else 16.dp,
                        top = 10.dp,
                        bottom = 10.dp,
                    ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (countdownSec != null) "$label (${countdownSec}s)" else label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                if (countdownSec != null) {
                    Spacer(Modifier.width(2.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCancelAutoSkip),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel auto-skip",
                            tint = Color(0xFFC8CEDF),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (countdownSec != null) {
                LinearProgressIndicator(
                    progress = { countdownFraction.coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                )
            }
        }
    }
}

@Composable
fun ResumedToastPill(
    visible: Boolean,
    positionMs: Long,
    onStartOver: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .shadow(12.dp, RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xDC1B1E2A), Color(0xEC090B12)),
                    ),
                )
                .liquidGlassRim(
                    cornerRadius = 999.dp,
                    rimHighlightColor = Color.White,
                    strokeWidth = 0.8.dp,
                )
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "Resumed ${formatPlaybackTime(positionMs)}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
            )
            TextButton(
                onClick = onStartOver,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "Start Over",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss resume notice",
                    tint = Color(0xFFB7BDD0),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubtitleSettingsSheet(
    sizeScale: Float,
    style: SubtitleStyle,
    raisedPosition: Boolean,
    autoSkipIntroOutro: Boolean,
    onSelectSizeScale: (Float) -> Unit,
    onSelectStyle: (SubtitleStyle) -> Unit,
    onToggleRaisedPosition: (Boolean) -> Unit,
    onToggleAutoSkip: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sizes = listOf(
        0.82f to "Small",
        1.0f to "Normal",
        1.25f to "Large",
        1.5f to "XL",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Subtitles & Playback",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(14.dp))

            // Live subtitle style preview
            val previewBg = when (style) {
                SubtitleStyle.BOXED -> Color(0xCC050608)
                SubtitleStyle.HIGH_CONTRAST -> Color(0xEE000000)
                else -> Color.Transparent
            }
            val previewTextColor = when (style) {
                SubtitleStyle.AMBER -> Color(0xFFFFD86B)
                SubtitleStyle.HIGH_CONTRAST -> Color(0xFFFFFF00)
                else -> Color.White
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A2233), Color(0xFF0E121B)),
                        ),
                    )
                    .liquidGlassRim(cornerRadius = 16.dp, rimHighlightColor = Color.White),
                contentAlignment = if (raisedPosition) Alignment.Center else Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(previewBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "The sky belongs to those who reach for it.",
                        fontSize = (13.5f * sizeScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = previewTextColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Subtitle Size",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sizes.forEach { (scale, label) ->
                    val selected = abs(sizeScale - scale) < 0.08f
                    LiquidGlassPill(
                        label = label,
                        selected = selected,
                        onClick = { onSelectSizeScale(scale) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Subtitle Style",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SubtitleStyle.entries.forEach { candidate ->
                    LiquidGlassPill(
                        label = candidate.label,
                        selected = candidate == style,
                        onClick = { onSelectStyle(candidate) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Raise Subtitles Higher",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Adds breathing room above player controls",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = raisedPosition,
                    onCheckedChange = onToggleRaisedPosition,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Skip Intro & Outro",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Starts a 5s cancelable countdown when detected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoSkipIntroOutro,
                    onCheckedChange = onToggleAutoSkip,
                )
            }
        }
    }
}
