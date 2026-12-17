package com.winlator.launcher

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures

fun Modifier.flyout(palette: WinPalette, transparent: Boolean): Modifier {
    val shape = RoundedCornerShape(8.dp)
    val bg = if (transparent) palette.mica else palette.card
    return this
        .shadow(18.dp, shape)
        .clip(shape)
        .background(bg)
        .border(1.dp, palette.stroke, shape)
}

@Composable
fun PressBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onTap = { onClick() },
                onLongPress = { onLongClick?.invoke() },
            )
        },
        content = content,
    )
}

@Composable
fun AppGlyph(
    app: WinAppId,
    modifier: Modifier = Modifier,
    size: Int = 28,
) {
    Box(
        modifier.size(size.dp).clip(RoundedCornerShape((size / 5).dp)).background(glyphTint(app).copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(glyphFor(app), null, tint = glyphTint(app), modifier = Modifier.size((size * 0.62f).dp))
    }
}

@Composable
fun BitmapGlyph(bitmap: ImageBitmap, modifier: Modifier = Modifier, size: Int = 28) {
    androidx.compose.foundation.Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = modifier.size(size.dp).clip(RoundedCornerShape((size / 5).dp)),
    )
}

@Composable
fun FlyoutLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Text(
        text,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        color = palette.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.card)
            .border(1.dp, palette.stroke, RoundedCornerShape(8.dp)),
        content = content,
    )
}

@Composable
fun ToggleRow(title: String, subtitle: String? = null, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { onChecked(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 14.sp)
            if (subtitle != null) Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
fun LinkRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = palette.accent, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 14.sp)
            if (subtitle != null) Text(subtitle, color = palette.textSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun IconCaption(
    label: String,
    selected: Boolean = false,
    onWallpaper: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    PressBox(onClick = onClick, onLongClick = onLongClick, modifier = Modifier.clip(RoundedCornerShape(4.dp))) {
        Column(
            Modifier
                .background(if (selected) palette.accent.copy(alpha = if (onWallpaper) 0.28f else 0.12f) else Color.Transparent)
                .border(
                    1.dp,
                    if (selected) palette.accent.copy(alpha = 0.8f) else Color.Transparent,
                    RoundedCornerShape(4.dp),
                )
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            icon()
            Text(
                label,
                color = if (onWallpaper) Color.White else palette.text,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
                style = if (onWallpaper) {
                    MaterialTheme.typography.bodyMedium.copy(
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 6f),
                    )
                } else {
                    MaterialTheme.typography.bodyMedium
                },
            )
        }
    }
}

@Composable
fun RowScope.TaskButton(
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalPalette.current
    PressBox(onClick = onClick, onLongClick = onLongClick, modifier = Modifier.size(40.dp)) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) palette.hover else Color.Transparent),
            )
            content()
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .size(width = 8.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.accent),
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 28.sp, fontWeight = FontWeight.Normal, modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
fun Muted(text: String) {
    Text(text, color = LocalPalette.current.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
fun Hairline() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.stroke))
}
