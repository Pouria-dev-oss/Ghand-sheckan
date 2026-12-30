package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

/** Ghand Sheckan brand gradients: the button rests blue, works amber, runs green. */
private const val GHAND_IDLE_TOP = 0xFF3B82F6
private const val GHAND_IDLE_BOTTOM = 0xFF1D4ED8
private const val GHAND_WORK_TOP = 0xFFF59E0B
private const val GHAND_WORK_BOTTOM = 0xFFD97706
private const val GHAND_RUN_TOP = 0xFF22C55E
private const val GHAND_RUN_BOTTOM = 0xFF15803D

private val BUTTON_SIZE = 210.dp
private const val TEXT_MAX_SP = 18f

/**
 * Ghand Sheckan home, Hiddify-like: the screen is one big round connect button and its status, so
 * anyone connects with a single touch; the server it uses, and its delay, sit in a chip above it,
 * and the server list and every setting stay one tap away in their own tabs.
 *
 * The state changes are animated: the button color melts from blue to amber to green, the working
 * state pulses inside a spinning ring, and the connected state breathes a soft green halo.
 */
@Composable
fun MainHomeTab(
    displayText: String,
    isRunning: Boolean,
    isTesting: Boolean,
    selectedServerName: String,
    selectedServerDelay: Long,
    onConnectToggle: () -> Unit,
    onTestConnection: () -> Unit,
    onChangeServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val busy = isTesting && !isRunning
    val haptics = LocalHapticFeedback.current

    val infiniteTransition = rememberInfiniteTransition(label = "homePulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (busy) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "homePulseScale"
    )
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = if (isRunning) 0.45f else 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "homeHalo"
    )

    // The two gradient colors melt into the next state instead of snapping.
    val topColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(GHAND_RUN_TOP)
            busy -> Color(GHAND_WORK_TOP)
            else -> Color(GHAND_IDLE_TOP)
        },
        animationSpec = tween(durationMillis = 450),
        label = "buttonTop"
    )
    val bottomColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(GHAND_RUN_BOTTOM)
            busy -> Color(GHAND_WORK_BOTTOM)
            else -> Color(GHAND_IDLE_BOTTOM)
        },
        animationSpec = tween(durationMillis = 450),
        label = "buttonBottom"
    )
    val haloColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(GHAND_RUN_TOP)
            busy -> Color(GHAND_WORK_TOP)
            else -> Color(GHAND_IDLE_TOP)
        },
        animationSpec = tween(durationMillis = 450),
        label = "haloColor"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // The server the connection will use, with its last measured delay; tapping it opens the servers.
            if (selectedServerName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier.clickable(onClick = onChangeServer)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .widthIn(max = 340.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_server_24dp),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = selectedServerName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 8.dp, end = 10.dp)
                                .weight(1f, fill = false)
                        )
                        if (selectedServerDelay > 0) {
                            val badgeColor = when {
                                selectedServerDelay < 300 -> Color(0xFF10B981)
                                selectedServerDelay < 800 -> Color(0xFFF59E0B)
                                else -> Color(0xFFF43F5E)
                            }
                            Text(
                                text = stringResource(R.string.server_test_delay_value, selectedServerDelay),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.home_pick_a_server),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .clickable(onClick = onChangeServer)
                )
            }

            Spacer(Modifier.height(28.dp))

            Box(contentAlignment = Alignment.Center) {
                // The connected halo: a soft, breathing ring of the same color.
                Box(
                    modifier = Modifier
                        .size(BUTTON_SIZE + 44.dp)
                        .graphicsLayer { alpha = haloAlpha }
                        .clip(CircleShape)
                        .background(haloColor)
                )
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(BUTTON_SIZE + 18.dp),
                        strokeWidth = 4.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }
                // The connect button itself: one touch, the whole smart flow runs behind it.
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(BUTTON_SIZE)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .shadow(elevation = 18.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(topColor, bottomColor)))
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConnectToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = if (isRunning) painterResource(R.drawable.ic_stop_24dp)
                        else painterResource(R.drawable.ic_play_24dp),
                        contentDescription = stringResource(
                            if (isRunning) R.string.acc_stop else R.string.acc_start
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(76.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // The status, the same text the old bar told, at a size a glance reads.
            Text(
                text = displayText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = TEXT_MAX_SP.sp,
                    lineHeight = (TEXT_MAX_SP * 1.3f).sp
                ),
                textAlign = TextAlign.Center,
                color = when {
                    isRunning -> MaterialTheme.colorScheme.tertiary
                    busy -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            if (isRunning) {
                TextButton(onClick = onTestConnection) {
                    Text(text = stringResource(R.string.home_test_connection))
                }
            }
        }
    }
}
