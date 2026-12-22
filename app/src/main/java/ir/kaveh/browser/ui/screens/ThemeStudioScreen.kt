package ir.kaveh.browser.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.ThemeConfig
import ir.kaveh.browser.ui.theme.ThemePreset
import java.util.Locale

@Composable
fun ThemeStudioScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val config = App.theme.config
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            App.theme.setBackgroundUri(uri.toString())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("ظاهر و تم", "Appearance and theme"),
                subtitle = "همهٔ گزینه‌ها رایگان و بدون اشتراک",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                SectionTitle(text = "پیش‌تنظیم‌ها")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeCatalog.presets.forEach { preset ->
                        PresetCard(
                            preset = preset,
                            selected = config.presetId == preset.id,
                            onClick = { App.theme.applyPreset(preset) },
                        )
                    }
                }

                SectionTitle(text = "رنگ اصلی")
                SwatchRow(
                    colors = ThemeCatalog.accentSwatches,
                    selected = config.accent,
                    onPick = { color ->
                        App.theme.update { it.copy(accent = color, presetId = "custom") }
                    },
                )

                SectionTitle(text = "رنگ دوم")
                SwatchRow(
                    colors = ThemeCatalog.secondarySwatches,
                    selected = config.accent2,
                    onPick = { color ->
                        App.theme.update { it.copy(accent2 = color, presetId = "custom") }
                    },
                )

                SectionTitle(text = "حالت نمایش")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionChip("هماهنگ با سیستم", config.darkMode == 0, onClick = {
                        App.theme.update { it.copy(darkMode = 0, presetId = "custom") }
                    })
                    OptionChip(tr("روشن", "On"), config.darkMode == 1, onClick = {
                        App.theme.update { it.copy(darkMode = 1, presetId = "custom") }
                    })
                    OptionChip("تیره", config.darkMode == 2, onClick = {
                        App.theme.update { it.copy(darkMode = 2, presetId = "custom") }
                    })
                }

                SectionTitle(text = "تنظیمات دقیق")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    LabeledSlider(
                        label = "شفافیت شیشه",
                        value = config.glassAlpha,
                        range = 0.2f..0.95f,
                        onChange = { v -> App.theme.update { it.copy(glassAlpha = v, presetId = "custom") } },
                    )
                    LabeledSlider(
                        label = "گردی گوشه‌ها",
                        value = config.cornerRadius,
                        range = 8f..40f,
                        onChange = { v -> App.theme.update { it.copy(cornerRadius = v, presetId = "custom") } },
                    )
                    LabeledSlider(
                        label = "تیرگی پس‌زمینه",
                        value = config.backgroundDim,
                        range = 0f..0.6f,
                        onChange = { v -> App.theme.update { it.copy(backgroundDim = v, presetId = "custom") } },
                    )
                    LabeledSlider(
                        label = "اندازهٔ قلم",
                        value = config.fontScale,
                        range = 0.85f..1.3f,
                        onChange = { v -> App.theme.update { it.copy(fontScale = v, presetId = "custom") } },
                    )
                    SwitchRow(
                        title = "گرادیان رنگی",
                        subtitle = "ترکیب رنگ اصلی و دوم روی پس‌زمینه",
                        checked = config.gradientEnabled,
                        onCheckedChange = { v ->
                            App.theme.update { it.copy(gradientEnabled = v, presetId = "custom") }
                        },
                    )
                    SwitchRow(
                        title = "نوار پایین مرورگر",
                        subtitle = "دکمه‌های قبلی، بعدی، خانه، تب‌ها و منو",
                        checked = config.showBottomBar,
                        onCheckedChange = { v ->
                            App.theme.update { it.copy(showBottomBar = v, presetId = "custom") }
                        },
                    )
                }

                SectionTitle(text = "پس‌زمینه")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (config.backgroundUri != null) {
                            "یک عکس برای پس‌زمینه انتخاب شده است."
                        } else {
                            "می‌توانید عکس دلخواه خود را پس‌زمینه کنید؛ فقط روی همین دستگاه ذخیره می‌شود."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "انتخاب عکس",
                            icon = Icons.Outlined.Image,
                            onClick = { picker.launch(arrayOf("image/*")) },
                        )
                        if (config.backgroundUri != null) {
                            PillButton(
                                text = "حذف عکس",
                                filled = false,
                                onClick = { App.theme.setBackgroundUri(null) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = "بازگشت به تنظیمات پیش‌فرض",
                    icon = Icons.Outlined.Refresh,
                    filled = false,
                    onClick = { App.theme.reset() },
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PresetCard(preset: ThemePreset, selected: Boolean, onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    val c = preset.config
    val shape = RoundedCornerShape(18.dp)
    val darkBg = Color(0xFF0A1626)
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(shape)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(c.accent),
                            Color(c.accent2),
                        ),
                    ),
                )
                .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.border, shape),
        ) {
            Box(
                modifier = Modifier
                    .padding(10.dp)
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.75f)),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) p.accent else p.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun SwatchRow(colors: List<Long>, selected: Long, onPick: (Long) -> Unit) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        colors.forEach { value ->
            val color = Color(value)
            val isSelected = selected == value
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) p.text else p.border,
                        shape = CircleShape,
                    )
                    .clickable { onPick(value) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val p = LocalKavehPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = String.format(Locale.US, "%.2f", value),
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = p.accent,
                activeTrackColor = p.accent,
                inactiveTrackColor = p.glass,
            ),
        )
    }
}
