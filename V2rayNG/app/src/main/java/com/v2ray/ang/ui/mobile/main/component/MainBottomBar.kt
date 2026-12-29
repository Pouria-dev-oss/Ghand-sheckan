package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainAction

/** Ghand Sheckan brand palette, Hiddify-like: a blue that rests, a green that runs, an amber that works. */
private val GhandIdleGradient = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
private val GhandWorkingGradient = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))
private val GhandConnectedGradient = Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))

private val BUTTON_SIZE = 64.dp
private val BAR_MAX_WIDTH = 480.dp
private const val TEXT_MAX_SP = 14f
private const val TEXT_MIN_SP = 10f
private const val TEXT_LINE_HEIGHT_FACTOR = 1.3f

/**
 * Ghand Sheckan connection card: a rounded track with the status, the server the connection will
 * use, and a big gradient round connect button, Hiddify-like.
 *
 * The button always sits on the physical right edge, in left-to-right and right-to-left languages
 * alike, and never moves, so the bar can be used with one hand. Tapping the track tests the current
 * server. While the smart connect updates the subscriptions or tests the servers, or while the
 * tunnel is coming up, the button pulses. On wide screens the bar is capped at [BAR_MAX_WIDTH] and
 * centered.
 */
@Composable
fun MainBottomBar(
    displayText: String,
    isRunning: Boolean,
    isTesting: Boolean,
    isDarkTheme: Boolean,
    selectedServerName: String,
    onAction: (MainAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val textLayoutDirection = LocalLayoutDirection.current

    val busy = isTesting && !isRunning

    // The track is tall enough for the two text lines at the largest size (at the current font scale), so its
    // height is the same whether the messages take one line or two, in every language.
    val twoLinesHeight = with(LocalDensity.current) {
        (TEXT_MAX_SP * TEXT_LINE_HEIGHT_FACTOR * 2).sp.toDp()
    }
    val trackHeight = maxOf(BUTTON_SIZE + 12.dp, twoLinesHeight + 26.dp)
    val buttonInset = (trackHeight - BUTTON_SIZE) / 2

    // The button rests blue, works amber, runs green; the change of state is animated.
    val buttonBrush = when {
        isRunning -> GhandConnectedGradient
        busy -> GhandWorkingGradient
        else -> GhandIdleGradient
    }

    // A soft pulse while the smart connect runs its steps, gone once the connection is up or idle.
    val infiniteTransition = rememberInfiniteTransition(label = "connectPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (busy) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "connectPulseScale"
    )

    Box(
        modifier = modifier
            // On wide screens (tablets, landscape) the bar keeps a phone-like width and stays centered
            // instead of stretching across the whole screen.
            .widthIn(max = BAR_MAX_WIDTH)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
    ) {
        // Forced left-to-right so that the button stays on the physical right edge in every language;
        // the message below gets the real layout direction back.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
            ) {
                // The clipped layer is separate from the button so its shadow is never cut off.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = Color(0x33000000))
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = { onAction(MainAction.TestCurrentServer) })
                )
                CompositionLocalProvider(LocalLayoutDirection provides textLayoutDirection) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth()
                            // Room for the button on the right; absolute so it does not flip with the language.
                            .absolutePadding(left = 24.dp, right = BUTTON_SIZE + buttonInset + 12.dp),
                    ) {
                        // At most two lines of a fixed line height, shrinking the font if needed, so a longer
                        // message (for example a ping result in Persian) never makes the bar taller.
                        var fontSizeSp by remember(displayText) { mutableFloatStateOf(TEXT_MAX_SP) }
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = fontSizeSp.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = (fontSizeSp * TEXT_LINE_HEIGHT_FACTOR).sp,
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.None
                                )
                            ),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { layout ->
                                if (layout.hasVisualOverflow && fontSizeSp > TEXT_MIN_SP) {
                                    fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(TEXT_MIN_SP)
                                }
                            },
                            modifier = Modifier.semantics { contentDescription = displayText }
                        )
                        if (selectedServerName.isNotBlank()) {
                            Text(
                                text = selectedServerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                // The gradient round button, where the connect and the stop live.
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = buttonInset)
                        .size(BUTTON_SIZE)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(buttonBrush)
                        .clickable { onAction(MainAction.ToggleService) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = if (isRunning) painterResource(R.drawable.ic_stop_24dp)
                        else painterResource(R.drawable.ic_play_24dp),
                        contentDescription = stringResource(
                            if (isRunning) R.string.acc_stop else R.string.acc_start
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
