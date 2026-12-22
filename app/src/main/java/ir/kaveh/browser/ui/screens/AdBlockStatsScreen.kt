package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.App
import ir.kaveh.browser.data.AdBlocker
import ir.kaveh.browser.data.AdCategory
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import java.util.Locale
import kotlin.math.roundToInt

/** Formats a count with grouping and (in Persian) Persian digits. */
internal fun abNum(value: Long): String {
    val grouped = String.format(Locale.US, "%,d", value)
    return if (App.store.language == "en") grouped else JalaliDate.toPersianDigits(grouped)
}

/** Human readable byte size for the "data saved" card. */
internal fun abBytes(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    val raw = when {
        bytes >= gb -> String.format(Locale.US, "%.2f", bytes / gb) to tr("گیگابایت", "GB")
        bytes >= mb -> String.format(Locale.US, "%.1f", bytes / mb) to tr("مگابایت", "MB")
        bytes >= kb -> String.format(Locale.US, "%.0f", bytes / kb) to tr("کیلوبایت", "KB")
        else -> bytes.toString() to tr("بایت", "B")
    }
    val digits = if (App.store.language == "en") raw.first else {
        JalaliDate.toPersianDigits(raw.first.replace(".", "٫"))
    }
    return "$digits ${raw.second}"
}

/** Human readable duration for the "time saved" card. */
internal fun abDuration(ms: Long): String {
    val totalSeconds = (ms / 1000.0).roundToInt().toLong()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    fun n(v: Long): String = if (App.store.language == "en") v.toString() else JalaliDate.toPersianDigits(v.toString())
    return when {
        hours > 0 -> tr(
            "${n(hours)} ساعت و ${n(minutes)} دقیقه",
            "${n(hours)} h ${n(minutes)} min",
        )
        minutes > 0 -> tr(
            "${n(minutes)} دقیقه و ${n(seconds)} ثانیه",
            "${n(minutes)} min ${n(seconds)} s",
        )
        else -> tr("${n(seconds)} ثانیه", "${n(seconds)} s")
    }
}

/**
 * Brave-style ad-blocking dashboard. Everything Kaveh blocks is counted on-device and shown
 * here: lifetime and today totals, breakdown by category, most-blocked hosts, estimated data
 * and time saved, and the size of the built-in filter list. Blocking is always on.
 */
@Composable
fun AdBlockStatsScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = androidx.compose.ui.platform.LocalContext.current
    val hostCount = remember(context) {
        runCatching { AdBlocker.ensureLoaded(context); AdBlocker.hostCount }.getOrDefault(0)
    }
    var confirmReset by remember { mutableStateOf(false) }

    val total = store.blockedTotal
    val today = store.blockedToday
    val dataSaved = store.dataSavedBytes
    val timeSaved = store.timeSavedMs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenTopBar(
            title = tr("مسدودسازی تبلیغات", "Ad blocking"),
            subtitle = tr("گزارش زندهٔ مسدودسازی روی همین دستگاه", "Live blocking report on this device"),
            onBack = { if (!nav.back()) nav.home() },
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // ------------------------------------------------------------ hero total
            val heroShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(Brush.verticalGradient(listOf(p.accent, p.accent2)))
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = tr("حفاظت فعال است", "Protection is on"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = tr(
                                "مسدودسازی تبلیغات و ردیاب‌ها همیشه روشن است",
                                "Ad and tracker blocking is always on",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = abNum(total),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 42.sp,
                )
                Text(
                    text = tr(
                        "تبلیغ و ردیاب از ابتدای نصب مسدود شده",
                        "ads and trackers blocked since install",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("امروز: ${abNum(today)} مورد", "Today: ${abNum(today)}"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.6f)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("کل: ${abNum(total)}", "Total: ${abNum(total)}"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ------------------------------------------------------------ saved data / time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.CloudOff,
                    value = abBytes(dataSaved),
                    label = tr("دادهٔ ذخیره‌شده", "Data saved"),
                    hint = tr("تقریبی", "Estimated"),
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Timer,
                    value = abDuration(timeSaved),
                    label = tr("زمان ذخیره‌شده", "Time saved"),
                    hint = tr("تقریبی", "Estimated"),
                )
            }

            Spacer(Modifier.height(4.dp))

            // ------------------------------------------------------------ category breakdown
            SectionTitle(text = tr("نوع موارد مسدودشده", "Blocked by category"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            ) {
                val categories = AdCategory.entries
                val maxValue = categories.maxOfOrNull { store.blockedInCategory(it) }?.coerceAtLeast(1L) ?: 1L
                categories.forEachIndexed { index, category ->
                    val count = store.blockedInCategory(category)
                    CategoryRow(
                        label = categoryLabel(category),
                        color = categoryColor(category),
                        count = count,
                        total = total,
                        fraction = (count.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f),
                    )
                    if (index < categories.lastIndex) {
                        Spacer(Modifier.height(12.dp))
                    }
                }
                if (total == 0L) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(
                            "هنوز چیزی مسدود نشده؛ کافی است چند سایت را باز کنید.",
                            "Nothing blocked yet; just open a few websites.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // ------------------------------------------------------------ top blocked hosts
            val topSites = remember(store.blockedBySite.toMap()) {
                store.blockedBySite.entries
                    .sortedByDescending { it.value }
                    .take(10)
            }
            if (topSites.isNotEmpty()) {
                SectionTitle(text = tr("پرتکرارترین موارد مسدودشده", "Most blocked hosts"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    val siteMax = topSites.maxOfOrNull { it.value }?.coerceAtLeast(1L) ?: 1L
                    topSites.forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(p.accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.key,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                val frac = (entry.value.toFloat() / siteMax.toFloat()).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(p.border),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.accent),
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = abNum(entry.value),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = p.accent,
                            )
                        }
                        if (index < topSites.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(p.border.copy(alpha = 0.6f)),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // ------------------------------------------------------------ filter list
            SectionTitle(text = tr("فهرست مسدودسازی", "Block list"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("${abNum(hostCount.toLong())} دامنه در فهرست", "${abNum(hostCount.toLong())} domains on the list"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.text,
                        )
                        Text(
                            text = tr(
                                "فهرست تبلیغات، ردیاب‌ها، تحلیلگرها و شبکه‌های اجتماعی همراه برنامه است و همیشه فعال می‌ماند.",
                                "The ads, trackers, analytics and social-network list ships with the app and stays on.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // ------------------------------------------------------------ how it works
            SectionTitle(text = tr("چگونه کار می‌کند؟", "How it works"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                TipRow(
                    icon = Icons.Outlined.Shield,
                    title = tr("مسدودسازی همیشگی", "Always-on blocking"),
                    body = tr(
                        "هر درخواستی که به دامنه‌های تبلیغاتی و ردیابی برود پیش از بارگذاری متوقف می‌شود؛ نیازی به روشن‌کردن دستی نیست.",
                        "Every request to an ad or tracking domain is stopped before it loads; there is no manual switch.",
                    ),
                )
                Spacer(Modifier.height(10.dp))
                TipRow(
                    icon = Icons.Outlined.Speed,
                    title = tr("سریع‌تر و کم‌مصرف‌تر", "Faster and lighter"),
                    body = tr(
                        "چون تبلیغ‌ها و اسکریپت‌های ردیابی دانلود نمی‌شوند، صفحه سبک‌تر باز می‌شود و داده و باتری کمتری مصرف می‌شود.",
                        "Because ads and tracking scripts are never downloaded, pages load lighter and use less data and battery.",
                    ),
                )
                Spacer(Modifier.height(10.dp))
                TipRow(
                    icon = Icons.Outlined.Info,
                    title = tr("آمار خصوصی", "Private statistics"),
                    body = tr(
                        "این آمار فقط روی همین دستگاه ذخیره می‌شود و به هیچ حسابی ارسال نمی‌شود.",
                        "These statistics are stored only on this device and are never sent to any account.",
                    ),
                )
            }

            Spacer(Modifier.height(16.dp))

            PillButton(
                text = tr("صفر کردن آمار", "Reset statistics"),
                icon = Icons.Outlined.Delete,
                onClick = { confirmReset = true },
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    "با صفر کردن آمار، شمارنده‌های کل و امروز پاک می‌شوند؛ فهرست مسدودسازی تغییری نمی‌کند.",
                    "Resetting clears the lifetime and today counters; the block list is untouched.",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            Spacer(Modifier.height(28.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(tr("صفر کردن آمار مسدودسازی؟", "Reset blocking statistics?")) },
            text = {
                Text(
                    tr(
                        "همهٔ شمارنده‌ها (کل و امروز) روی همین دستگاه صفر می‌شوند.",
                        "All counters (lifetime and today) on this device will be cleared.",
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    store.resetBlockedStats()
                    confirmReset = false
                }) { Text(tr("صفر کن", "Reset")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(tr("انصراف", "Cancel")) }
            },
        )
    }
}

@Composable
private fun StatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    GlassCard(
        modifier = modifier,
        radius = 22.dp,
        strong = true,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(p.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = p.textMuted,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = p.textMuted.copy(alpha = 0.7f),
        )
    }
}

private fun categoryLabel(category: AdCategory): String = when (category) {
    AdCategory.ADS -> tr("تبلیغات", "Ads")
    AdCategory.TRACKERS -> tr("ردیاب‌ها", "Trackers")
    AdCategory.ANALYTICS -> tr("تحلیلگرها و آمارگیرها", "Analytics")
    AdCategory.SOCIAL -> tr("شبکه‌های اجتماعی", "Social networks")
    AdCategory.OTHER -> tr("سایر", "Other")
}

private fun categoryColor(category: AdCategory): Color = when (category) {
    AdCategory.ADS -> Color(0xFFE5484D)
    AdCategory.TRACKERS -> Color(0xFF6E56CF)
    AdCategory.ANALYTICS -> Color(0xFFF28C28)
    AdCategory.SOCIAL -> Color(0xFF2F80ED)
    AdCategory.OTHER -> Color(0xFF3BA676)
}

@Composable
private fun CategoryRow(
    label: String,
    color: Color,
    count: Long,
    total: Long,
    fraction: Float,
) {
    val p = LocalKavehPalette.current
    val percent = if (total > 0L) ((count * 100f) / total.toFloat()).roundToInt() else 0
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (App.store.language == "en") "${abNum(count)} ($percent%)" else
                    tr("${abNum(count)} (${JalaliDate.toPersianDigits(percent.toString())}٪)", "${abNum(count)} (${JalaliDate.toPersianDigits(percent.toString())}%)"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(p.border),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

@Composable
private fun TipRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    val p = LocalKavehPalette.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
            )
        }
    }
}
