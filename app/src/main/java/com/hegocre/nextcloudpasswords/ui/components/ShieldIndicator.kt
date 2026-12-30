package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.hegocre.nextcloudpasswords.R
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl
import kotlin.math.PI
import kotlin.math.sin

/**
 * A shield around a lock, for waiting until something is loaded. The lock snaps shut, and the shield is
 * drawn again and again.
 *
 * @param outcome Fills the shield and stands still. Null while it is loading.
 * @param progress Draws only this part of the shield, from 0 to 1, with the lock open. For a list that is
 * being pulled down.
 */
@Composable
fun ShieldIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    filledLockColor: Color = MaterialTheme.colorScheme.onPrimary,
    outcome: ShieldOutcome? = null,
    progress: (() -> Float)? = null
) {
    val drawing = remember { ShieldDrawing() }
    val done by animateFloatAsState(
        targetValue = if (outcome != null) 1f else 0f,
        animationSpec = tween(DONE_MILLIS, easing = FastOutSlowInEasing),
        label = "done"
    )
    val filledColor by animateColorAsState(
        targetValue = when (outcome) {
            ShieldOutcome.Connected -> ConnectedGreen
            ShieldOutcome.NotConnected -> NotConnectedRed
            else -> color
        },
        animationSpec = tween(DONE_MILLIS),
        label = "filledColor"
    )
    val closedWhenDone by animateFloatAsState(
        targetValue = if (outcome == ShieldOutcome.NotConnected) 0f else 1f,
        animationSpec = tween(DONE_MILLIS, easing = EaseOutBack),
        label = "closedWhenDone"
    )
    // Not while it stands still, because drawing it all the time would use up the battery
    val time = if (progress != null || done == 1f) null else {
        rememberInfiniteTransition(label = "shield").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(LOOP_MILLIS, easing = LinearEasing)),
            label = "time"
        )
    }
    val description = when (outcome) {
        ShieldOutcome.Connected -> stringResource(R.string.server_connected)
        ShieldOutcome.NotConnected -> stringResource(R.string.server_not_connected)
        else -> null
    }

    Canvas(
        modifier = modifier.semantics {
            if (description != null) contentDescription = description
            if (progress != null) {
                progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f)
            } else if (outcome == null) {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
        }
    ) {
        val moment = if (time != null) ShieldMoment.at(time.value) else
            ShieldMoment(lineEnd = progress?.invoke()?.coerceIn(0f, 1f) ?: 1f)
        with(drawing) {
            draw(moment.towardsDone(done, closedWhenDone), lerp(color, filledColor, done), filledLockColor)
        }
    }
}

/**
 * Shows whether the server answered when it was last asked, and asks it again when tapped.
 *
 * @param isConnected Null if it was not asked yet, which is shown like loading.
 */
@Composable
fun ConnectionButton(isConnected: Boolean?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.raisedControl,
        border = RaisedControlBorder(),
        shadowElevation = RaisedControlElevation,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            ShieldIndicator(
                modifier = Modifier.size(28.dp),
                outcome = isConnected?.let { ShieldOutcome.of(it) }
            )
        }
    }
}

/** How the loading ended. Without any server it is only [Done]. */
enum class ShieldOutcome {
    Done, Connected, NotConnected;

    companion object {
        /** @param isConnected Null if there is no server, or it was not asked yet. */
        fun of(isConnected: Boolean?) = when (isConnected) {
            true -> Connected
            false -> NotConnected
            null -> Done
        }
    }
}

/**
 * What the shield looks like at one moment. The part of its line from [lineStart] to [lineEnd] is
 * drawn, and [closed] goes a little over 1 while the lock snaps shut.
 */
internal data class ShieldMoment(
    val lineStart: Float = 0f,
    val lineEnd: Float = 1f,
    val closed: Float = 0f,
    val pulse: Float = 0f,
    val filled: Float = 0f
) {
    fun towardsDone(done: Float, closedWhenDone: Float = 1f) = if (done == 0f) this else ShieldMoment(
        lineStart = lerp(lineStart, 0f, done),
        lineEnd = lerp(lineEnd, 1f, done),
        closed = lerp(closed, closedWhenDone, done),
        pulse = lerp(pulse, 0f, done),
        filled = done
    )

    companion object {
        /**
         * @param time From 0 to 1. Both ends look the same, a whole shield with an open lock, which is
         * also all that is shown if animations are turned off.
         */
        fun at(time: Float) = ShieldMoment(
            lineStart = if (time < LINE_GONE) FastOutSlowInEasing.transform(time.within(0.4f, LINE_GONE)) else 0f,
            lineEnd = if (time < LINE_GONE) 1f else FastOutSlowInEasing.transform(time.within(LINE_GONE, 1f)),
            closed = EaseOutBack.transform(time.within(0.02f, 0.16f)) -
                    FastOutSlowInEasing.transform(time.within(0.52f, 0.68f)),
            pulse = time.within(0.09f, 0.4f)
        )

        private const val LINE_GONE = 0.66f

        private fun Float.within(start: Float, end: Float) = ((this - start) / (end - start)).coerceIn(0f, 1f)
    }
}

/** Draws on a square of 24 by 24, which is then scaled to the size that there is. */
private class ShieldDrawing {
    private val shield = addPathNodes(
        "M12 2.2L18.9 4.7Q20 5.1 20 6.3V11.4C20 16.3 16.8 20.2 12 21.8C7.2 20.2 4 16.3 4 11.4V6.3Q4 5.1 5.1 4.7Z"
    ).toPath()
    private val shackle = addPathNodes("M9.7 13.2V9.4a2.3 2.3 0 0 1 4.6 0V11.2").toPath()
    private val lock = Path().apply {
        fillType = PathFillType.EvenOdd
        addRoundRect(RoundRect(8.1f, 11.1f, 15.9f, 16.7f, CornerRadius(1.4f)))
        addOval(Rect(center = Offset(12f, 13.9f), radius = 0.9f))
    }
    private val line = PathMeasure().apply { setPath(shield, forceClosed = true) }
    private val visibleLine = Path()

    fun DrawScope.draw(moment: ShieldMoment, color: Color, filledLockColor: Color) {
        val stroke = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pop = sin(moment.pulse * PI.toFloat()) * 0.05f

        scale(scale = size.minDimension / 24f, pivot = Offset.Zero) {
            if (moment.pulse > 0f && moment.pulse < 1f) {
                scale(scale = 1f + moment.pulse * 0.3f, pivot = Middle) {
                    drawPath(shield, color, alpha = (1f - moment.pulse) * 0.45f, style = Stroke(width = 1f))
                }
            }
            scale(scale = 1f + pop, pivot = Middle) {
                drawPath(shield, color, alpha = lerp(0.14f, 1f, moment.filled))
                visibleLine.rewind()
                line.getSegment(moment.lineStart * line.length, moment.lineEnd * line.length, visibleLine)
                drawPath(visibleLine, color, style = stroke)

                val lockColor = lerp(color, filledLockColor, moment.filled)
                translate(top = (1f - moment.closed) * -2f) { drawPath(shackle, lockColor, style = stroke) }
                drawPath(lock, lockColor)
            }
        }
    }

    private companion object {
        val Middle = Offset(12f, 12f)
    }
}

// Both are readable on light and dark, and unlike the wine red of the app
private val ConnectedGreen = Color(0xFF26944A)
private val NotConnectedRed = Color(0xFFD93025)

private const val LOOP_MILLIS = 1900
private const val DONE_MILLIS = 220
