package ir.kaveh.browser.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.R
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(radius)
    val fill = if (strong) p.glassStrong else p.glass
    var m = modifier
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, p.border, shape)
    if (onClick != null) {
        m = m.clickable { onClick() }
    }
    Column(modifier = m.padding(contentPadding), content = content)
}

/** Soft shadow that keeps white backdrop titles legible over busy photos. */
@Composable
fun backdropTextShadow(): Shadow? {
    val p = LocalKavehPalette.current
    return if (p.onBackdrop) {
        Shadow(
            color = Color.Black.copy(alpha = 0.62f),
            offset = Offset(0f, 2f),
            blurRadius = 6f,
        )
    } else {
        null
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val p = LocalKavehPalette.current
    val shadow = backdropTextShadow()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconCircleButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = tr("بازگشت", "Back"),
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(shadow = shadow),
                fontWeight = FontWeight.Bold,
                color = p.backdropText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
                    color = p.backdropTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    filled: Boolean = false,
    size: Dp = 38.dp,
) {
    val p = LocalKavehPalette.current
    val shape = CircleShape
    val bg = if (filled) {
        Modifier.background(Brush.horizontalGradient(listOf(p.accent, p.accent2)), shape)
    } else {
        Modifier.background(p.glass, shape).border(1.dp, p.border, shape)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: if (filled) p.onAccent else p.text,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    icon: ImageVector? = null,
    accentOverride: Color? = null,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(50)
    val bg = if (filled) {
        Modifier.background(
            Brush.horizontalGradient(listOf(accentOverride ?: p.accent, p.accent2)),
            shape,
        )
    } else {
        Modifier.background(p.glass, shape).border(1.dp, p.border, shape)
    }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .then(bg)
            .let { if (enabled) it.clickable { onClick() } else it }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) p.onAccent else p.text,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (filled) p.onAccent else p.text,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    val p = LocalKavehPalette.current
    val shadow = backdropTextShadow()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(shadow = shadow),
            fontWeight = FontWeight.Bold,
            color = p.backdropText,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onAccent,
                checkedTrackColor = p.accent,
                uncheckedThumbColor = p.textMuted,
                uncheckedTrackColor = p.glass,
                uncheckedBorderColor = p.border,
            ),
        )
    }
}

@Composable
fun ActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    tint: Color? = null,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(p.glass),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = p.textMuted,
                modifier = Modifier.padding(start = 8.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = null,
                tint = p.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun OptionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(50)
    val bg = if (selected) {
        Modifier.background(Brush.horizontalGradient(listOf(p.accent, p.accent2)), shape)
    } else {
        Modifier.background(p.glass, shape).border(1.dp, p.border, shape)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(bg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) p.onAccent else p.text,
        )
    }
}

@Composable
fun InfoNote(text: String, modifier: Modifier = Modifier, tint: Color? = null) {
    val p = LocalKavehPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.glass)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = tint ?: p.textMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
        )
    }
}

/**
 * Reserved advertising slot. It renders a clean, labeled placeholder now and will be wired to an
 * ad SDK later using the configured slot id (BuildConfig.AD_SLOT_ID / KAVEH_AD_SLOT_ID).
 */
@Composable
fun AdSlot(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    slotId: String = BuildConfig.AD_SLOT_ID,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.glass)
            .border(1.dp, p.accent.copy(alpha = 0.28f), shape)
            .padding(horizontal = 12.dp, vertical = if (compact) 10.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 34.dp else 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(p.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Campaign,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(if (compact) 18.dp else 21.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("جایگاه تبلیغات", "Ad slot"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (slotId.isBlank()) tr("رزرو شده", "Reserved") else tr("آمادهٔ اتصال", "Ready"),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.accent,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (slotId.isBlank()) {
                    tr(
                        "این فضا برای نمایش تبلیغات در نظر گرفته شده و فعلاً خالی است.",
                        "This space is reserved for advertising and is currently empty.",
                    )
                } else {
                    tr(
                        "این فضا به جایگاه تبلیغاتی پیکربندی‌شده وصل می‌شود.",
                        "This space connects to the configured ad slot.",
                    )
                },
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    val p = LocalKavehPalette.current
    val shadow = backdropTextShadow()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(p.glass),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(shadow = shadow),
            fontWeight = FontWeight.Bold,
            color = p.backdropText,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
                color = p.backdropTextMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The Kaveh mark: the blue «K» brand icon fitted on a clean white tile. Used everywhere the
 * app shows its logo (wordmark, home header, about card, new-tab favicon, lock screen…).
 */
@Composable
fun KavehLogo(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Color(0x1A0B2A4A), shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.kaveh_logo),
            contentDescription = tr("نشان کاوه", "Kaveh logo"),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(0.76f),
        )
    }
}
