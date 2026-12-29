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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

/** Ghand Sheckan brand gradients: the button rests blue, works amber, runs green. */
private val GhandIdleGradient = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
private val GhandWorkingGradient = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))
private val GhandConnectedGradient = Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D)))

private val BUTTON_SIZE = 200.dp
private const val TEXT_MAX_SP = 18f

/**
 * Ghand Sheckan home, Hiddify-like: the screen is one big round connect button and its status, so
 * anyone connects with a single touch; the server it uses, and its delay, sit in a chip above it,
 * and the server list and every setting stay one tap away in their own tabs.
 *
 * While the smart connect updates the subscriptions or tests the servers, the button pulses inside
 * a spinning ring; connected, it rests green.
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
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .widthIn(max = 320.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = selectedServerName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 16.dp, end = if (selectedServerDelay > 0) 64.dp else 16.dp)
                        )
                        if (selectedServerDelay > 0) {
                            val badgeColor = when {
                                selectedServerDelay < 300 -> MaterialTheme.colorScheme.tertiary
                                selectedServerDelay < 800 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.error
                            }
                            Text(
                                text = stringResource(R.string.server_test_delay_value, selectedServerDelay),
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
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
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(BUTTON_SIZE + 16.dp),
                        strokeWidth = 4.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }
                // The connect button itself: one touch, the whole smart flow runs behind it.
                Box(
                    modifier = Modifier
                        .size(BUTTON_SIZE)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .shadow(elevation = 16.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(
                            when {
                                isRunning -> GhandConnectedGradient
                                busy -> GhandWorkingGradient
                                else -> GhandIdleGradient
                            }
                        )
                        .clickable(onClick = onConnectToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = if (isRunning) painterResource(R.drawable.ic_stop_24dp)
                        else painterResource(R.drawable.ic_play_24dp),
                        contentDescription = stringResource(
                            if (isRunning) R.string.acc_stop else R.string.acc_start
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(72.dp)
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
                color = if (isRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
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
