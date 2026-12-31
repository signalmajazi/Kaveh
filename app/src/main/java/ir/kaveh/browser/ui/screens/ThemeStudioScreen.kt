package ir.kaveh.browser.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.components.backdropTextShadow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.BackdropScene
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.SceneBackdrop
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.ThemeCodec
import ir.kaveh.browser.ui.theme.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@Composable
fun ThemeStudioScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val config = App.theme.config
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var urlText by remember { mutableStateOf("") }
    var urlLoading by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf(false) }
    var codeCopied by remember { mutableStateOf(false) }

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

    val saveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ThemeCodec.toJson(App.theme.config.copy(backgroundUri = null)).toByteArray())
                }
            }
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
                subtitle = tr("همهٔ گزینه‌ها رایگان و بدون اشتراک", "Every option is free, no subscription"),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                SectionTitle(text = tr("تم‌های آماده", "Ready-made themes"))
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

                SectionTitle(text = tr("پس‌زمینه‌ها", "Backgrounds"))
                Text(
                    text = tr(
                        "پس‌زمینه‌های آماده مثل تصویر روزانهٔ بینگ؛ یکی را انتخاب کنید یا عکس خودتان را بگذارید.",
                        "Built-in backdrops like Bing's daily picture; pick one or use your own photo.",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SceneCard(
                        scene = null,
                        selected = config.backgroundUri == null && config.backgroundScene == null && !config.autoSceneDaily,
                        accent = p.accent,
                        onClick = { App.theme.setScene(null) },
                    )
                    (ThemeCatalog.photos + ThemeCatalog.scenes.filter { !it.isPhoto }).forEach { scene ->
                        SceneCard(
                            scene = scene,
                            selected = !config.autoSceneDaily && config.backgroundUri == null && config.backgroundScene == scene.id,
                            accent = p.accent,
                            onClick = { App.theme.setScene(scene.id) },
                        )
                    }
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    SwitchRow(
                        title = tr("تغییر خودکار روزانه", "Change automatically every day"),
                        subtitle = tr(
                            "هر روز یک پس‌زمینهٔ تازه، مثل صفحهٔ اصلی بینگ",
                            "A fresh backdrop every day, like Bing's home page",
                        ),
                        checked = config.autoSceneDaily,
                        onCheckedChange = { v -> App.theme.setAutoSceneDaily(v) },
                    )
                }

                Spacer(Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (config.backgroundUri != null) {
                            tr("یک عکس برای پس‌زمینه انتخاب شده است.", "A photo is set as the background.")
                        } else {
                            tr(
                                "می‌توانید عکس دلخواه خود را از گالری یا با نشانی اینترنتی پس‌زمینه کنید؛ فقط روی همین دستگاه ذخیره می‌شود.",
                                "Choose a photo from your gallery or from a web address; it is stored only on this device.",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = tr("انتخاب از گالری", "Choose from gallery"),
                            icon = Icons.Outlined.Image,
                            onClick = { picker.launch(arrayOf("image/*")) },
                        )
                        if (config.backgroundUri != null) {
                            PillButton(
                                text = tr("حذف عکس", "Remove photo"),
                                filled = false,
                                onClick = { App.theme.setBackgroundUri(null) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it; urlError = false },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(tr("نشانی اینترنتی عکس", "Image web address")) },
                        placeholder = { Text("https://…") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text,
                            focusedLabelColor = p.accent,
                            unfocusedLabelColor = p.textMuted,
                            cursorColor = p.accent,
                        ),
                    )
                    if (urlError) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                "دریافت عکس از این نشانی ممکن نشد؛ نشانی را بررسی کنید.",
                                "Could not download an image from this address; please check the link.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.danger,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = if (urlLoading) tr("در حال دریافت…", "Downloading…") else tr("افزودن از نشانی", "Use this address"),
                            icon = Icons.Outlined.Link,
                            onClick = {
                                val url = urlText.trim()
                                if (url.isEmpty() || urlLoading) return@PillButton
                                urlLoading = true
                                urlError = false
                                scope.launch {
                                    val path = withContext(Dispatchers.IO) { downloadBackground(context, url) }
                                    urlLoading = false
                                    if (path != null) {
                                        App.theme.setBackgroundUri(Uri.fromFile(File(path)).toString())
                                        urlText = ""
                                    } else {
                                        urlError = true
                                    }
                                }
                            },
                        )
                        if (urlLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = p.accent,
                            )
                        }
                    }
                }

                SectionTitle(text = tr("تیرگی و بلور", "Dim and blur"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    LabeledSlider(
                        label = tr("تیرگی پس‌زمینه", "Background dim"),
                        value = config.backgroundDim,
                        range = 0f..0.6f,
                        onChange = { v -> App.theme.update { it.copy(backgroundDim = v) } },
                    )
                    LabeledSlider(
                        label = tr("مات‌کردن پس‌زمینه", "Background blur"),
                        value = config.backgroundBlur,
                        range = 0f..24f,
                        onChange = { v -> App.theme.update { it.copy(backgroundBlur = v) } },
                    )
                }

                SectionTitle(text = tr("رنگ‌ها", "Colors"))
                Text(
                    text = tr("رنگ اصلی", "Primary color"),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
                )
                Spacer(Modifier.height(6.dp))
                SwatchRow(
                    colors = ThemeCatalog.accentSwatches,
                    selected = config.accent,
                    onPick = { color ->
                        App.theme.update { it.copy(accent = color, presetId = "custom") }
                    },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("رنگ دوم", "Secondary color"),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
                )
                Spacer(Modifier.height(6.dp))
                SwatchRow(
                    colors = ThemeCatalog.secondarySwatches,
                    selected = config.accent2,
                    onPick = { color ->
                        App.theme.update { it.copy(accent2 = color, presetId = "custom") }
                    },
                )

                SectionTitle(text = tr("حالت نمایش", "Display mode"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionChip(tr("هماهنگ با سیستم", "Match system"), config.darkMode == 0, onClick = {
                        App.theme.update { it.copy(darkMode = 0, presetId = "custom") }
                    })
                    OptionChip(tr("روشن", "Light"), config.darkMode == 1, onClick = {
                        App.theme.update { it.copy(darkMode = 1, presetId = "custom") }
                    })
                    OptionChip(tr("تیره", "Dark"), config.darkMode == 2, onClick = {
                        App.theme.update { it.copy(darkMode = 2, presetId = "custom") }
                    })
                }

                SectionTitle(text = tr("تنظیمات دقیق", "Fine tuning"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    LabeledSlider(
                        label = tr("شفافیت شیشه", "Glass opacity"),
                        value = config.glassAlpha,
                        range = 0.2f..0.95f,
                        onChange = { v -> App.theme.update { it.copy(glassAlpha = v, presetId = "custom") } },
                    )
                    LabeledSlider(
                        label = tr("گردی گوشه‌ها", "Corner roundness"),
                        value = config.cornerRadius,
                        range = 8f..40f,
                        onChange = { v -> App.theme.update { it.copy(cornerRadius = v, presetId = "custom") } },
                    )
                    LabeledSlider(
                        label = tr("اندازهٔ قلم", "Font size"),
                        value = config.fontScale,
                        range = 0.85f..1.3f,
                        onChange = { v -> App.theme.update { it.copy(fontScale = v, presetId = "custom") } },
                    )
                    SwitchRow(
                        title = tr("گرادیان رنگی", "Color gradient"),
                        subtitle = tr("ترکیب رنگ اصلی و دوم روی پس‌زمینه", "Blend the primary and secondary colors into the background"),
                        checked = config.gradientEnabled,
                        onCheckedChange = { v ->
                            App.theme.update { it.copy(gradientEnabled = v, presetId = "custom") }
                        },
                    )
                    SwitchRow(
                        title = tr("نوار پایین مرورگر", "Browser bottom bar"),
                        subtitle = tr("دکمه‌های خانه، تب‌ها و منو", "Home, tabs and menu buttons"),
                        checked = config.showBottomBar,
                        onCheckedChange = { v ->
                            App.theme.update { it.copy(showBottomBar = v, presetId = "custom") }
                        },
                    )
                }

                SectionTitle(text = tr("اشتراک‌گذاری تم", "Share theme"))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr(
                            "تم را به‌صورت کد یا فایل با دوستانتان به اشتراک بگذارید؛ عکس شخصی شما همراه تم فرستاده نمی‌شود.",
                            "Share your theme with friends as a code or a file; your personal photo is not included.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = tr("کپی کد تم", "Copy theme code"),
                            icon = Icons.Outlined.Share,
                            onClick = {
                                clipboard.setText(AnnotatedString(ThemeCodec.encode(config)))
                                codeCopied = true
                            },
                        )
                        PillButton(
                            text = tr("ارسال کد", "Send code"),
                            filled = false,
                            onClick = {
                                val code = ThemeCodec.encode(App.theme.config)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, code)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, tr("اشتراک تم", "Share theme")))
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (codeCopied) {
                        Text(
                            text = tr("کد تم کپی شد.", "Theme code copied."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.success,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    PillButton(
                        text = tr("ذخیرهٔ فایل تم", "Save theme file"),
                        filled = false,
                        onClick = { saveFile.launch("kaveh-theme.json") },
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it; importError = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(tr("کد تم دریافتی", "Received theme code")) },
                        placeholder = { Text("KV1.…") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text,
                            focusedLabelColor = p.accent,
                            unfocusedLabelColor = p.textMuted,
                            cursorColor = p.accent,
                        ),
                    )
                    if (importError) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr("این کد معتبر نیست.", "This code is not valid."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.danger,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PillButton(
                        text = tr("اعمال کد", "Apply code"),
                        filled = false,
                        onClick = {
                            if (App.theme.applySharedCode(importText.trim())) {
                                importText = ""
                                importError = false
                            } else {
                                importError = true
                            }
                        },
                    )
                }

                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = tr("بازگشت به تنظیمات پیش‌فرض", "Reset to default theme"),
                    icon = Icons.Outlined.Refresh,
                    filled = false,
                    onClick = { App.theme.reset() },
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Downloads an image from a web address into the app's private storage and returns its path. */
private fun downloadBackground(context: Context, url: String): String? = runCatching {
    val proxy = ir.kaveh.browser.browser.ProxyController.javaProxy()
    val connection = ((if (proxy != null) URL(url).openConnection(proxy) else URL(url).openConnection()) as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 20_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Kaveh")
    }
    try {
        if (connection.responseCode !in 200..299) return@runCatching null
        val dir = File(context.filesDir, "theme_backgrounds").apply { mkdirs() }
        val target = File(dir, "bg_${System.currentTimeMillis()}.img")
        connection.inputStream.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(target.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || target.length() > 25L * 1024 * 1024) {
            target.delete()
            return@runCatching null
        }
        // Remove older downloaded images to keep private storage small.
        dir.listFiles()?.filter { it.name != target.name }?.forEach { it.delete() }
        target.absolutePath
    } finally {
        connection.disconnect()
    }
}.getOrNull()

@Composable
private fun SceneCard(
    scene: BackdropScene?,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .width(118.dp)
            .clip(shape)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF0D2637), Color(0xFF12305A))),
                )
                .border(if (selected) 2.dp else 1.dp, if (selected) accent else p.border, shape),
        ) {
            val thumb = scene?.thumbRes ?: scene?.drawableRes
            if (scene != null && thumb != null) {
                Image(
                    painter = painterResource(thumb),
                    contentDescription = scene.displayName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (scene != null) {
                SceneBackdrop(sceneId = scene.id, modifier = Modifier.fillMaxSize())
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = scene?.displayName ?: tr("بدون پس‌زمینه", "No backdrop"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) accent else p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PresetCard(preset: ThemePreset, selected: Boolean, onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    val c = preset.config
    val shape = RoundedCornerShape(18.dp)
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
            text = preset.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) p.accent else p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
