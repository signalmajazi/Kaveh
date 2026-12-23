package ir.kaveh.browser.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

@Immutable
data class KavehPalette(
    val dark: Boolean,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val text: Color,
    val textMuted: Color,
    /** True when a photo/scene backdrop is painted behind the screen (titles switch to white). */
    val onBackdrop: Boolean = false,
    /** Text color for headings/labels that sit directly on the backdrop, never on a card. */
    val backdropText: Color = text,
    /** Muted variant of [backdropText]. */
    val backdropTextMuted: Color = textMuted,
    val glass: Color,
    val glassStrong: Color,
    val border: Color,
    val bgBase: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
)

private val DefaultPalette = KavehPalette(
    dark = true,
    accent = Color(0xFF19C7B4),
    accent2 = Color(0xFF3B82F6),
    onAccent = Color(0xFF04121C),
    text = Color(0xFFF3F7FB),
    textMuted = Color(0xB3FFFFFF),
    glass = Color(0x16FFFFFF),
    glassStrong = Color(0xE60E1B2C),
    border = Color(0x24FFFFFF),
    bgBase = Color(0xFF081320),
    bgTop = Color(0xFF0D2637),
    bgMid = Color(0xFF0C1F3A),
    bgBottom = Color(0xFF050B14),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
)

val LocalKavehPalette = compositionLocalOf { DefaultPalette }

/**
 * Kaveh's single, flat brand color (one green tone, no gradient) used for the «کاوه» wordmark
 * and the Kaveh logo badge everywhere in the app.
 */
val KavehBrandColor = Color(0xFF0D8A7A)

/**
 * Kaveh's own light palette (warm paper + deep teal) used for the home/search page and the
 * browser chrome. It stays light even when the user chose a dark theme for the rest of the app,
 * so search results and the address bar never turn black and unreadable.
 */
val ChromeLightPalette = KavehPalette(
    dark = false,
    accent = Color(0xFF0D8A7A),
    accent2 = Color(0xFF245E9E),
    onAccent = Color.White,
    text = Color(0xFF132420),
    textMuted = Color(0xFF566862),
    glass = Color(0xFFEDF4F1),
    glassStrong = Color(0xFFFFFFFF),
    border = Color(0xFFD2E0DA),
    bgBase = Color(0xFFFAF8F2),
    bgTop = Color(0xFFFFFDF8),
    bgMid = Color(0xFFF3F8F5),
    bgBottom = Color(0xFFE7F0EC),
    danger = Color(0xFFC2413B),
    success = Color(0xFF0E7C4A),
    warning = Color(0xFFB86E00),
)

private fun buildPalette(config: ThemeConfig, dark: Boolean): KavehPalette {
    val accent = Color(config.accent)
    val accent2 = Color(config.accent2)
    val onBackdrop = config.hasBackdrop
    return if (dark) {
        KavehPalette(
            dark = true,
            accent = accent,
            accent2 = accent2,
            onAccent = Color(0xFF04121C),
            text = Color(0xFFF3F7FB),
            textMuted = Color(0xFFF3F7FB).copy(alpha = 0.68f),
            onBackdrop = onBackdrop,
            backdropText = Color.White,
            backdropTextMuted = Color.White.copy(alpha = 0.86f),
            glass = Color.White.copy(alpha = (config.glassAlpha * 0.16f).coerceIn(0.05f, 0.28f)),
            glassStrong = Color(0xFF0E1B2C).copy(alpha = 0.94f),
            border = Color.White.copy(alpha = 0.16f),
            bgBase = Color(0xFF081320),
            bgTop = if (config.gradientEnabled) lerp(Color(0xFF0A1626), accent, 0.30f) else Color(0xFF0B1624),
            bgMid = if (config.gradientEnabled) lerp(Color(0xFF0B1B2E), accent2, 0.26f) else Color(0xFF0A1622),
            bgBottom = Color(0xFF050B14),
            danger = Color(0xFFFF6B6B),
            success = Color(0xFF34D399),
            warning = Color(0xFFFBBF24),
        )
    } else {
        KavehPalette(
            dark = false,
            accent = accent,
            accent2 = accent2,
            onAccent = Color.White,
            text = Color(0xFF0D1B2A),
            textMuted = Color(0xFF0D1B2A).copy(alpha = 0.62f),
            onBackdrop = onBackdrop,
            backdropText = if (onBackdrop) Color.White else Color(0xFF0D1B2A),
            backdropTextMuted = if (onBackdrop) Color.White.copy(alpha = 0.88f) else Color(0xFF0D1B2A).copy(alpha = 0.62f),
            glass = Color.White.copy(alpha = config.glassAlpha.coerceIn(0.55f, 0.95f)),
            glassStrong = Color.White.copy(alpha = 0.96f),
            border = Color.White.copy(alpha = 0.70f),
            bgBase = Color(0xFFEEF4FA),
            bgTop = if (config.gradientEnabled) lerp(Color(0xFFF2F8FB), accent, 0.30f) else Color(0xFFF2F6FA),
            bgMid = if (config.gradientEnabled) lerp(Color(0xFFF4F6FC), accent2, 0.22f) else Color(0xFFF1F4F9),
            bgBottom = Color(0xFFE6EDF6),
            danger = Color(0xFFDC2626),
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
        )
    }
}

fun kavehFontFamily(): FontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private fun withFamily(base: Typography, family: FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.f(),
        displayMedium = base.displayMedium.f(),
        displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(),
        headlineMedium = base.headlineMedium.f(),
        headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(),
        titleMedium = base.titleMedium.f(),
        titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(),
        bodyMedium = base.bodyMedium.f(),
        bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(),
        labelMedium = base.labelMedium.f(),
        labelSmall = base.labelSmall.f(),
    )
}

@Composable
fun KavehTheme(config: ThemeConfig, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (config.darkMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    val palette = remember(config, dark) { buildPalette(config, dark) }
    val typography = remember { withFamily(Typography(), kavehFontFamily()) }
    val colors = remember(palette) {
        if (palette.dark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                secondary = palette.accent2,
                onSecondary = Color.White,
                background = palette.bgBase,
                onBackground = palette.text,
                surface = palette.bgBase,
                onSurface = palette.text,
                error = palette.danger,
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                secondary = palette.accent2,
                onSecondary = Color.White,
                background = palette.bgBase,
                onBackground = palette.text,
                surface = palette.bgBase,
                onSurface = palette.text,
                error = palette.danger,
            )
        }
    }
    val density = LocalDensity.current
    val direction = if (App.store.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalKavehPalette provides palette,
        LocalDensity provides Density(density.density, density.fontScale * config.fontScale),
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content,
        )
    }
}

/**
 * Flat background color for a full-screen root. Returns [fallback] normally, or transparent
 * when the user picked a photo or a built-in scene so [KavehBackground] shows through.
 */
@Composable
fun kavehScreenBackground(fallback: Color): Color {
    val hasBackdrop = runCatching { App.theme.config.hasBackdrop }.getOrDefault(false)
    return if (hasBackdrop) Color.Transparent else fallback
}

@Composable
fun KavehBackground(config: ThemeConfig) {
    val p = LocalKavehPalette.current
    val brush = remember(p.bgTop, p.bgMid, p.bgBottom) {
        Brush.linearGradient(
            colors = listOf(p.bgTop, p.bgMid, p.bgBottom),
            start = Offset.Zero,
            end = Offset(900f, 1900f),
        )
    }
    val dayOfYear = remember {
        java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
    }
    val scene = if (config.backgroundUri.isNullOrBlank()) {
        ThemeCatalog.sceneFor(config, dayOfYear)
    } else {
        null
    }
    val blurDp = config.backgroundBlur.coerceIn(0f, 24f)
    val contentModifier = if (blurDp > 0.5f) {
        Modifier.fillMaxSize().blur(blurDp.dp)
    } else {
        Modifier.fillMaxSize()
    }
    Box(modifier = Modifier.fillMaxSize().background(brush)) {
        val uri = config.backgroundUri
        if (!uri.isNullOrBlank()) {
            val context = LocalContext.current
            var bitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(uri) {
                bitmap = withContext(Dispatchers.IO) { loadBackgroundBitmap(context, uri) }
            }
            val image = bitmap
            if (image != null) {
                Box(modifier = contentModifier) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    p.bgTop.copy(alpha = if (p.dark) 0.55f else 0.35f),
                                    p.bgBase.copy(alpha = if (p.dark) 0.45f else 0.30f),
                                ),
                            ),
                        ),
                )
            }
        } else if (scene != null) {
            Box(modifier = contentModifier) {
                SceneBackdrop(sceneId = scene.id, modifier = Modifier.fillMaxSize())
            }
            // Soft veil so the top bar, cards and labels stay readable over the picture.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = if (p.dark) 0.34f else 0.30f),
                                Color.Transparent,
                                p.bgBase.copy(alpha = if (p.dark) 0.35f else 0.18f),
                            ),
                        ),
                    ),
            )
        }
        // Extra scrim across the status bar / top-bar area: white backdrop titles need contrast
        // even on bright winter photos.
        if (!config.backgroundUri.isNullOrBlank() || scene != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = if (p.dark) 0.42f else 0.44f),
                            0.16f to Color.Black.copy(alpha = if (p.dark) 0.16f else 0.18f),
                            0.32f to Color.Transparent,
                            1f to Color.Transparent,
                        ),
                    ),
            )
        }
        if (config.backgroundDim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = config.backgroundDim * if (p.dark) 0.9f else 0.45f)),
            )
        }
    }
}

private fun openBackgroundStream(context: Context, uriString: String): InputStream? {
    val uri = Uri.parse(uriString)
    return if (uri.scheme == "file") {
        uri.path?.let { java.io.File(it).inputStream() }
    } else {
        context.contentResolver.openInputStream(uri)
    }
}

private fun loadBackgroundBitmap(context: Context, uriString: String): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openBackgroundStream(context, uriString)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
    if (maxSide <= 0) return@runCatching null
    var sample = 1
    while (maxSide / sample > 1440) sample *= 2
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
    }
    val bitmap: android.graphics.Bitmap? = openBackgroundStream(context, uriString)?.use { input: InputStream ->
        BitmapFactory.decodeStream(input, null, opts)
    }
    bitmap?.asImageBitmap()
}.getOrNull()
