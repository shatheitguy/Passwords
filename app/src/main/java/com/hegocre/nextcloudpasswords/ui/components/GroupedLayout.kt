package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hegocre.nextcloudpasswords.ui.theme.groupedCard
import com.hegocre.nextcloudpasswords.ui.theme.isLight
import com.hegocre.nextcloudpasswords.ui.theme.raisedControl

// Building blocks for the look shared with the iPhone app: round buttons, large titles and
// rounded cards that group related fields.

/** A round button that floats above the content. [filled] marks the main action of a screen. */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    filled: Boolean = false,
    isLoading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = !isLoading,
        shape = CircleShape,
        color = if (filled) colors.primary else colors.raisedControl,
        contentColor = if (filled) colors.onPrimary else colors.onSurface,
        border = if (filled) null else RaisedControlBorder(),
        shadowElevation = RaisedControlElevation,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = if (filled) colors.onPrimary else colors.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(imageVector = icon, contentDescription = contentDescription)
            }
        }
    }
}

/** A thin line, which on dark looks like light on the edge of glass: brightest at the top and bottom. */
@Composable
fun RaisedControlBorder(): BorderStroke {
    val colors = MaterialTheme.colorScheme
    return if (colors.isLight()) BorderStroke(0.5.dp, colors.outlineVariant) else GlassEdge
}

private val GlassEdge = BorderStroke(
    1.dp,
    Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.3f),
        0.07f to Color.White.copy(alpha = 0.14f),
        0.25f to Color.White.copy(alpha = 0.07f),
        0.5f to Color.White.copy(alpha = 0.04f),
        0.75f to Color.White.copy(alpha = 0.07f),
        0.93f to Color.White.copy(alpha = 0.14f),
        1f to Color.White.copy(alpha = 0.3f)
    )
)

val RaisedControlElevation = 2.dp

@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() }
    )
}

/** The bar at the top of a page: a small centered [title] between its buttons. */
@Composable
fun PageBar(
    title: String,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp)
    ) {
        // Both sides are as wide as a button, so that the title is in the middle
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.width(48.dp)) { start() }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).semantics { heading() }
        )
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.width(48.dp)) { end() }
    }
}

/**
 * A rounded card with an optional [title] above it, which can have an [action] at its end. Separate
 * the rows of the card with [CardDivider].
 */
@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
        if (title != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = CardContentPadding).padding(bottom = 8.dp)
            ) {
                SectionTitle(text = title, modifier = Modifier.weight(1f))
                action()
            }
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.groupedCard,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
fun CardDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        modifier = Modifier.padding(horizontal = CardContentPadding)
    )
}

/** One field of a [GroupedCard]: a small grey [label] above its value, with an action at the end. */
@Composable
fun CardField(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    value: @Composable ColumnScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.combinedClickable(
                    onClickLabel = onClickLabel,
                    onClick = onClick
                ) else Modifier
            )
            .heightIn(min = 64.dp)
            .padding(start = CardContentPadding, end = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            value()
        }
        trailing?.invoke()
    }
}

val CardContentPadding = 20.dp
