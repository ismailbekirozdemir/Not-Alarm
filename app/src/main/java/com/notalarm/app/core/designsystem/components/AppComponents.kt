package com.notalarm.app.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notalarm.app.core.designsystem.LocalAppTokens

@Composable
fun NotAlarmCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.cardRadius)
    val resolvedContainer = containerColor ?: tokens.colors.surface
    val resolvedBorder = when {
        highlighted -> BorderStroke(1.5.dp, tokens.colors.accent)
        borderColor != null -> BorderStroke(tokens.shapes.borderWidth, borderColor)
        tokens.shapes.usesBorders -> BorderStroke(tokens.shapes.borderWidth, tokens.colors.border)
        else -> null
    }

    if (onClick != null) {
        Surface(
            modifier = modifier,
            onClick = onClick,
            shape = shape,
            color = resolvedContainer,
            border = resolvedBorder,
            tonalElevation = 0.dp,
            shadowElevation = tokens.shapes.cardElevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = resolvedContainer,
            border = resolvedBorder,
            tonalElevation = 0.dp,
            shadowElevation = tokens.shapes.cardElevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val tokens = LocalAppTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = tokens.typography.label,
            color = tokens.colors.inkMuted
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = tokens.typography.monoMeta,
                color = tokens.colors.inkSecondary
            )
        }
    }
}

@Composable
fun <T> SegmentedSelector(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    val outerShape = RoundedCornerShape(tokens.shapes.controlRadius)
    val itemRadius = (tokens.shapes.controlRadius - 2.dp).coerceAtLeast(2.dp)
    val itemShape = RoundedCornerShape(itemRadius)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(tokens.colors.surfaceSubtle)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, outerShape)
                } else {
                    Modifier
                }
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(if (isSelected) tokens.colors.surface else Color.Transparent)
                    .then(
                        if (isSelected && tokens.shapes.usesBorders) {
                            Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, itemShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(option),
                    style = tokens.typography.label,
                    color = if (isSelected) tokens.colors.inkPrimary else tokens.colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NotAlarmEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val tokens = LocalAppTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(tokens.shapes.controlRadius))
                .background(tokens.colors.surfaceSubtle)
                .then(
                    if (tokens.shapes.usesBorders) {
                        Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, RoundedCornerShape(tokens.shapes.controlRadius))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.colors.inkSecondary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = tokens.typography.title,
            color = tokens.colors.inkPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = tokens.typography.body,
            color = tokens.colors.inkSecondary,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(18.dp))
            action()
        }
    }
}
