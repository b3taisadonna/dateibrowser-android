package com.b3ta.dateibrowser.ui.components

import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b3ta.dateibrowser.ui.design.DesignStyle
import com.b3ta.dateibrowser.ui.design.LocalDesign

/**
 * Full-screen background: gradients for Nebula, flat poster yellow for
 * Blockpost, OLED black with scanlines for Phosphor.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val design = LocalDesign.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(design.backgroundGradient))
            .drawBehind {
                if (design.scanlines) {
                    val step = 4.dp.toPx()
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = design.accent.copy(alpha = 0.045f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }
            }
    ) {
        content()
    }
}

/** Static panel in the look of the active design. */
@Composable
fun DesignSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val design = LocalDesign.current
    val shape = RoundedCornerShape(design.corner)
    Box(
        modifier = modifier
            .then(
                if (design.hardShadow) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = design.shadowColor,
                            topLeft = Offset(5.dp.toPx(), 5.dp.toPx()),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(design.corner.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(design.surface)
            .border(design.outlineWidth, design.outline, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

/**
 * Clickable / D-pad focusable surface. This is where the three designs differ
 * the most: Nebula glows, Blockpost snaps with a hard shadow, Phosphor
 * switches to a full neon frame.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit
) {
    val design = LocalDesign.current
    var focused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (focused) design.focusScale else 1f,
        label = "focusScale"
    )
    val shadowOffset by animateDpAsState(
        targetValue = if (focused) 8.dp else 5.dp,
        label = "shadowOffset"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> design.accent
            focused -> if (design.style == DesignStyle.NEBULA) design.accentAlt else design.accent
            else -> design.outline
        },
        label = "borderColor"
    )
    val borderWidth = if (focused || selected) design.outlineWidth + 1.dp else design.outlineWidth
    val shape = RoundedCornerShape(design.corner)

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .then(
                if (design.hardShadow) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = design.shadowColor,
                            topLeft = Offset(shadowOffset.toPx(), shadowOffset.toPx()),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(design.corner.toPx())
                        )
                    }
                } else if (design.glass && focused) {
                    Modifier.shadow(
                        elevation = 18.dp,
                        shape = shape,
                        ambientColor = design.accent,
                        spotColor = design.accentAlt
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(if (selected) design.accent.copy(alpha = 0.22f) else design.surface)
            .border(borderWidth, borderColor, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

/** Styled one-line text input used for search, rename and new folder. */
@Composable
fun DesignTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    val design = LocalDesign.current
    val shape = RoundedCornerShape(design.cornerSmall)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = TextStyle(
            color = design.onSurface,
            fontFamily = design.fontFamily,
            fontSize = 15.sp
        ),
        cursorBrush = SolidColor(design.accent),
        modifier = modifier
            .clip(shape)
            .background(design.surfaceAlt)
            .border(design.outlineWidth, design.outline, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = design.onSurface.copy(alpha = 0.5f),
                        fontFamily = design.fontFamily,
                        fontSize = 15.sp
                    )
                }
                inner()
            }
        }
    )
}

/** File-type icon that follows the design's colour language. */
@Composable
fun FileIcon(
    isDirectory: Boolean,
    mimeType: String?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val design = LocalDesign.current
    val (icon, tint) = fileIconSpec(isDirectory, mimeType, name)
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = when {
            isDirectory -> design.accent
            else -> tint.copy(alpha = if (design.dark) 0.95f else 1f)
        },
        modifier = modifier.size(size)
    )
}

private fun fileIconSpec(isDirectory: Boolean, mimeType: String?, name: String): Pair<ImageVector, Color> {
    if (isDirectory) return Icons.Rounded.Folder to Color(0xFF7C4DFF)
    val lower = name.lowercase()
    val mime = mimeType.orEmpty()
    return when {
        mime.startsWith("image/") -> Icons.Rounded.Image to Color(0xFF22D3EE)
        mime.startsWith("video/") -> Icons.Rounded.Movie to Color(0xFFFF5A5F)
        mime.startsWith("audio/") -> Icons.Rounded.MusicNote to Color(0xFFFFB000)
        mime == "application/pdf" -> Icons.Rounded.PictureAsPdf to Color(0xFFFF5A5F)
        lower.endsWith(".apk") -> Icons.Rounded.Android to Color(0xFF39FF14)
        lower.endsWith(".zip") || lower.endsWith(".tar") || lower.endsWith(".gz") ||
            lower.endsWith(".7z") || lower.endsWith(".rar") -> Icons.Rounded.Archive to Color(0xFFFFB000)
        mime.startsWith("text/") || lower.endsWith(".md") || lower.endsWith(".json") ||
            lower.endsWith(".xml") || lower.endsWith(".kt") || lower.endsWith(".csv") ->
            Icons.Rounded.Description to Color(0xFF7C4DFF)
        else -> Icons.Rounded.InsertDriveFile to Color(0xFF8888AA)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val design = LocalDesign.current
    Text(
        text = text.uppercase(),
        color = design.onBackground.copy(alpha = 0.6f),
        fontFamily = design.fontFamily,
        fontSize = 11.sp,
        letterSpacing = 1.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun DesignDivider(modifier: Modifier = Modifier) {
    val design = LocalDesign.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(design.outlineWidth.coerceAtLeast(1.dp))
            .background(design.outline)
    )
}

/** Small pill/chip used for sort options, breadcrumbs and action hints. */
@Composable
fun DesignChip(
    text: String,
    onClick: (() -> Unit)? = null,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null
) {
    val design = LocalDesign.current
    val shape = RoundedCornerShape(if (design.style == DesignStyle.PHOSPHOR) 0.dp else 99.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(shape)
            .background(if (active) design.accent else design.surfaceAlt)
            .border(design.outlineWidth, if (active) design.accent else design.outline, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        leading?.invoke()
        Text(
            text = text,
            color = if (active) design.onAccent else design.onSurface,
            fontFamily = design.fontFamily,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
fun VerticalSpacer(height: Dp) {
    Spacer(Modifier.height(height))
}

@Composable
fun HorizontalSpacer(width: Dp) {
    Spacer(Modifier.width(width))
}

@Composable
fun FillRow(content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        content()
    }
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    val design = LocalDesign.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            color = design.onBackground.copy(alpha = 0.5f),
            fontFamily = design.fontFamily,
            fontSize = 13.sp
        )
    }
}
