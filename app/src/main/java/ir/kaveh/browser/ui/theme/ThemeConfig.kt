package ir.kaveh.browser.ui.theme

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.annotation.DrawableRes
import ir.kaveh.browser.R
import ir.kaveh.browser.ui.i18n.tr
import org.json.JSONObject
import java.nio.charset.StandardCharsets

data class ThemeConfig(
    val presetId: String = "aurora_sea",
    val accent: Long = 0xFF19C7B4,
    val accent2: Long = 0xFF3B82F6,
    val gradientEnabled: Boolean = true,
    /** 0 = follow system, 1 = light, 2 = dark */
    val darkMode: Int = 1,
    val glassAlpha: Float = 0.58f,
    val cornerRadius: Float = 28f,
    val backgroundDim: Float = 0.22f,
    /** Blur radius applied to the backdrop photo/scene (dp). 0 = sharp. */
    val backgroundBlur: Float = 0f,
    val fontScale: Float = 1f,
    /** User-picked photo (content:// URI). Takes precedence over [backgroundScene]. */
    val backgroundUri: String? = null,
    /** Built-in backdrop scene id, or null for the plain theme gradient. Defaults to a bundled winter photo. */
    val backgroundScene: String? = "photo_tree",
    /** Rotate the built-in backdrop every day (like Bing's daily picture). */
    val autoSceneDaily: Boolean = false,
    val showBottomBar: Boolean = true,
) {
    /** True when a photo or a built-in scene should paint the backdrop instead of the flat gradient. */
    val hasBackdrop: Boolean
        get() = !backgroundUri.isNullOrBlank() || backgroundScene != null
}

data class ThemePreset(
    val id: String,
    val name: String,
    val nameEn: String,
    val config: ThemeConfig,
) {
    val displayName: String get() = tr(name, nameEn)
}

/**
 * A built-in backdrop: either an illustrated scene drawn in Compose ([drawableRes] == null) or a
 * bundled photo shipped in drawable-nodpi ([drawableRes] != null, with [thumbRes] for pickers).
 */
data class BackdropScene(
    val id: String,
    val name: String,
    val nameEn: String,
    @DrawableRes val drawableRes: Int? = null,
    @DrawableRes val thumbRes: Int? = null,
) {
    val displayName: String get() = tr(name, nameEn)
    val isPhoto: Boolean get() = drawableRes != null
}

object ThemeCatalog {

    /** Default backdrop: one of the bundled winter photos so the app ships with a real picture. */
    const val DEFAULT_SCENE_ID = "photo_tree"

    val presets: List<ThemePreset> = listOf(
        ThemePreset(
            id = "aurora_sea",
            name = "دریای سپیده",
            nameEn = "Dawn Sea",
            config = ThemeConfig(
                presetId = "aurora_sea",
                accent = 0xFF19C7B4,
                accent2 = 0xFF3B82F6,
                gradientEnabled = true,
                darkMode = 1,
                glassAlpha = 0.58f,
                cornerRadius = 28f,
                backgroundDim = 0.22f,
            ),
        ),
        ThemePreset(
            id = "neon_teal",
            name = "نئون سبزآبی",
            nameEn = "Neon Teal",
            config = ThemeConfig(
                presetId = "neon_teal",
                accent = 0xFF10B981,
                accent2 = 0xFF3B82F6,
                gradientEnabled = true,
                darkMode = 1,
                glassAlpha = 0.78f,
                cornerRadius = 26f,
                backgroundDim = 0.08f,
            ),
        ),
        ThemePreset(
            id = "midnight",
            name = "نیمه‌شب",
            nameEn = "Midnight",
            config = ThemeConfig(
                presetId = "midnight",
                accent = 0xFF8B7CFF,
                accent2 = 0xFF38BDF8,
                gradientEnabled = true,
                darkMode = 2,
                glassAlpha = 0.50f,
                cornerRadius = 30f,
                backgroundDim = 0.30f,
            ),
        ),
        ThemePreset(
            id = "paper",
            name = "کاغذی",
            nameEn = "Paper",
            config = ThemeConfig(
                presetId = "paper",
                accent = 0xFFB45309,
                accent2 = 0xFF0F766E,
                gradientEnabled = false,
                darkMode = 1,
                glassAlpha = 0.86f,
                cornerRadius = 20f,
                backgroundDim = 0.04f,
            ),
        ),
        ThemePreset(
            id = "rose_glass",
            name = "شیشه‌ای صورتی",
            nameEn = "Rose Glass",
            config = ThemeConfig(
                presetId = "rose_glass",
                accent = 0xFFF472B6,
                accent2 = 0xFFA78BFA,
                gradientEnabled = true,
                darkMode = 2,
                glassAlpha = 0.52f,
                cornerRadius = 32f,
                backgroundDim = 0.28f,
            ),
        ),
    )

    /** Built-in illustrated backdrops, in the spirit of Bing's daily picture. */
    val scenes: List<BackdropScene> = listOf(
        BackdropScene("dawn", "سپیده‌دم کوهستان", "Mountain Dawn"),
        BackdropScene("ocean", "ساحل اقیانوس", "Ocean Shore"),
        BackdropScene("aurora", "شفق قطبی", "Aurora Night"),
        BackdropScene("desert", "کویر طلایی", "Golden Dunes"),
        BackdropScene("lake", "دریاچهٔ آرام", "Calm Lake"),
        BackdropScene("stars", "آسمان پرستاره", "Starry Sky"),
        // Bundled winter photos: picked from the picker exactly like the drawn scenes.
        BackdropScene(
            "photo_ginkgo",
            "برگ‌های زرد در برف",
            "Yellow leaves in snow",
            drawableRes = R.drawable.bg_winter_ginkgo,
            thumbRes = R.drawable.bg_winter_ginkgo_thumb,
        ),
        BackdropScene(
            "photo_branch",
            "شاخه‌های یخ‌زده",
            "Frosted branches",
            drawableRes = R.drawable.bg_winter_branch,
            thumbRes = R.drawable.bg_winter_branch_thumb,
        ),
        BackdropScene(
            "photo_tree",
            "درخت برفی",
            "Snowy tree",
            drawableRes = R.drawable.bg_winter_tree,
            thumbRes = R.drawable.bg_winter_tree_thumb,
        ),
    )

    /** Photo-only backdrops, shown in their own row above the drawn scenes. */
    val photos: List<BackdropScene> get() = scenes.filter { it.isPhoto }

    /** Resolves which built-in scene is showing right now for the given day of year. */
    fun sceneFor(config: ThemeConfig, dayOfYear: Int): BackdropScene? {
        if (scenes.isEmpty()) return null
        if (config.autoSceneDaily) {
            val index = ((dayOfYear % scenes.size) + scenes.size) % scenes.size
            return scenes[index]
        }
        val id = config.backgroundScene ?: return null
        return scenes.firstOrNull { it.id == id }
    }

    val accentSwatches: List<Long> = listOf(
        0xFF19C7B4, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444,
        0xFFF472B6, 0xFF8B5CF6, 0xFFF2C063, 0xFF06B6D4, 0xFF84CC16,
    )

    val secondarySwatches: List<Long> = listOf(
        0xFF3B82F6, 0xFF8B5CF6, 0xFFF472B6, 0xFFF59E0B, 0xFF10B981,
        0xFF06B6D4, 0xFFEF4444, 0xFFF2C063, 0xFF14B8A6, 0xFF6366F1,
    )

    val quickLinkColors: List<Long> = listOf(
        0xFFEF4444, 0xFFF59E0B, 0xFF10B981, 0xFF3B82F6,
        0xFF8B5CF6, 0xFF19C7B4, 0xFFEC4899, 0xFF6366F1,
    )

    fun preset(id: String): ThemePreset? = presets.firstOrNull { it.id == id }

    fun defaultConfig(): ThemeConfig = presets.first().config
}

/**
 * JSON (de)serialisation for [ThemeConfig]. Shared by the repository (local persistence) and by
 * [encodeThemeCode] / [decodeThemeCode] so a theme can be sent to a friend as a short code.
 */
object ThemeCodec {

    private const val PREFIX = "KV1."

    fun toJson(c: ThemeConfig): String = JSONObject()
        .put("presetId", c.presetId)
        .put("accent", c.accent)
        .put("accent2", c.accent2)
        .put("gradientEnabled", c.gradientEnabled)
        .put("darkMode", c.darkMode)
        .put("glassAlpha", c.glassAlpha.toDouble())
        .put("cornerRadius", c.cornerRadius.toDouble())
        .put("backgroundDim", c.backgroundDim.toDouble())
        .put("backgroundBlur", c.backgroundBlur.toDouble())
        .put("fontScale", c.fontScale.toDouble())
        .put("backgroundUri", c.backgroundUri ?: JSONObject.NULL)
        .put("backgroundScene", c.backgroundScene ?: JSONObject.NULL)
        .put("autoSceneDaily", c.autoSceneDaily)
        .put("showBottomBar", c.showBottomBar)
        .toString()

    fun fromJson(raw: String, base: ThemeConfig = ThemeCatalog.defaultConfig()): ThemeConfig? = runCatching {
        val o = JSONObject(raw)
        val scenePresent = o.has("backgroundScene")
        ThemeConfig(
            presetId = o.optString("presetId", base.presetId),
            accent = o.optLong("accent", base.accent),
            accent2 = o.optLong("accent2", base.accent2),
            gradientEnabled = o.optBoolean("gradientEnabled", base.gradientEnabled),
            darkMode = o.optInt("darkMode", base.darkMode).coerceIn(0, 2),
            glassAlpha = o.optDouble("glassAlpha", base.glassAlpha.toDouble()).toFloat().coerceIn(0.2f, 0.95f),
            cornerRadius = o.optDouble("cornerRadius", base.cornerRadius.toDouble()).toFloat().coerceIn(8f, 40f),
            backgroundDim = o.optDouble("backgroundDim", base.backgroundDim.toDouble()).toFloat().coerceIn(0f, 0.6f),
            backgroundBlur = o.optDouble("backgroundBlur", base.backgroundBlur.toDouble()).toFloat().coerceIn(0f, 24f),
            fontScale = o.optDouble("fontScale", base.fontScale.toDouble()).toFloat().coerceIn(0.85f, 1.3f),
            backgroundUri = if (o.has("backgroundUri") && !o.isNull("backgroundUri")) o.optString("backgroundUri") else null,
            backgroundScene = if (!scenePresent) base.backgroundScene
            else if (o.isNull("backgroundScene")) null
            else o.optString("backgroundScene").ifBlank { null },
            autoSceneDaily = o.optBoolean("autoSceneDaily", base.autoSceneDaily),
            showBottomBar = o.optBoolean("showBottomBar", base.showBottomBar),
        )
    }.getOrNull()

    /** Encodes the shareable parts of a theme (the local photo URI is never shared). */
    fun encode(c: ThemeConfig): String {
        val shared = c.copy(backgroundUri = null)
        val bytes = toJson(shared).toByteArray(StandardCharsets.UTF_8)
        return PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }

    fun decode(code: String): ThemeConfig? {
        val trimmed = code.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        return runCatching {
            val bytes = Base64.decode(trimmed.removePrefix(PREFIX), Base64.NO_WRAP or Base64.URL_SAFE)
            fromJson(String(bytes, StandardCharsets.UTF_8))
        }.getOrNull()
    }
}

class ThemeRepository(context: Context) {

    private val prefs = context.getSharedPreferences("kaveh_theme", Context.MODE_PRIVATE)

    var config by mutableStateOf(load())
        private set

    fun update(transform: (ThemeConfig) -> ThemeConfig) {
        config = transform(config)
        save()
    }

    fun applyPreset(preset: ThemePreset) {
        config = preset.config.copy(
            backgroundUri = config.backgroundUri,
            backgroundScene = config.backgroundScene,
            autoSceneDaily = config.autoSceneDaily,
            fontScale = config.fontScale,
            showBottomBar = config.showBottomBar,
        )
        save()
    }

    /** Picks a local photo; replaces any built-in scene so the photo is what the user sees. */
    fun setBackgroundUri(uri: String?) {
        config = config.copy(
            backgroundUri = uri,
            backgroundScene = if (uri != null) null else config.backgroundScene,
            autoSceneDaily = if (uri != null) false else config.autoSceneDaily,
        )
        save()
    }

    /** Picks one of the built-in scenes; drops any local photo and turns off daily rotation. */
    fun setScene(sceneId: String?) {
        config = config.copy(
            backgroundScene = sceneId,
            backgroundUri = null,
            autoSceneDaily = false,
        )
        save()
    }

    fun setAutoSceneDaily(enabled: Boolean) {
        config = config.copy(
            autoSceneDaily = enabled,
            backgroundUri = if (enabled) null else config.backgroundUri,
            backgroundScene = if (enabled && config.backgroundScene == null) {
                ThemeCatalog.photos.firstOrNull()?.id ?: ThemeCatalog.scenes.firstOrNull()?.id
            } else {
                config.backgroundScene
            },
        )
        save()
    }

    /** Imports a theme shared as a code; keeps the local photo untouched. */
    fun applySharedCode(code: String): Boolean {
        val decoded = ThemeCodec.decode(code) ?: return false
        config = decoded.copy(backgroundUri = config.backgroundUri)
        save()
        return true
    }

    fun reset() {
        config = ThemeCatalog.defaultConfig()
        save()
    }

    private fun save() {
        persist(config)
    }

    private fun persist(c: ThemeConfig) {
        prefs.edit().putString(KEY, ThemeCodec.toJson(c)).apply()
    }

    private fun load(): ThemeConfig {
        val raw = prefs.getString(KEY, null) ?: return ThemeCatalog.defaultConfig()
        val parsed = ThemeCodec.fromJson(raw) ?: ThemeCatalog.defaultConfig()
        // v1 -> v2: the old default followed the system dark theme, which turned the browser and
        // search pages dark on phones using night mode. Migrate "follow system" to light once;
        // anyone who explicitly picks dark later keeps it.
        if (prefs.getInt(KEY_THEME_VERSION, 1) < 2) {
            val migrated = if (parsed.darkMode == 0) parsed.copy(darkMode = 1) else parsed
            prefs.edit().putInt(KEY_THEME_VERSION, 2).apply()
            if (migrated != parsed) persist(migrated)
            return migrated
        }
        if (prefs.getInt(KEY_THEME_VERSION, 2) < 3) {
            // v2 -> v3: v2 never stored scene fields, so fromJson restores the default backdrop.
            prefs.edit().putInt(KEY_THEME_VERSION, 3).apply()
            persist(parsed)
        }
        if (prefs.getInt(KEY_THEME_VERSION, 3) < 4) {
            // v3 -> v4: the old default scene was the drawn "dawn" gradient. Move that untouched
            // default to the bundled winter photo; a user-picked photo or other scene is kept.
            prefs.edit().putInt(KEY_THEME_VERSION, 4).apply()
            val migrated = if (
                parsed.backgroundUri.isNullOrBlank() &&
                !parsed.autoSceneDaily &&
                parsed.backgroundScene == "dawn"
            ) {
                parsed.copy(backgroundScene = ThemeCatalog.DEFAULT_SCENE_ID)
            } else {
                parsed
            }
            if (migrated != parsed) persist(migrated)
            return migrated
        }
        return parsed
    }

    private companion object {
        const val KEY = "theme_json"
        const val KEY_THEME_VERSION = "theme_version"
    }
}
