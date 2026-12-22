package ir.kaveh.browser.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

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
    val fontScale: Float = 1f,
    val backgroundUri: String? = null,
    val showBottomBar: Boolean = true,
)

data class ThemePreset(
    val id: String,
    val name: String,
    val config: ThemeConfig,
)

object ThemeCatalog {

    val presets: List<ThemePreset> = listOf(
        ThemePreset(
            id = "aurora_sea",
            name = "دریای سپیده",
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
            fontScale = config.fontScale,
            showBottomBar = config.showBottomBar,
        )
        save()
    }

    fun setBackgroundUri(uri: String?) {
        config = config.copy(backgroundUri = uri)
        save()
    }

    fun reset() {
        config = ThemeCatalog.defaultConfig()
        save()
    }

    private fun save() {
        persist(config)
    }

    private fun persist(c: ThemeConfig) {
        prefs.edit().putString(KEY, serialize(c)).apply()
    }

    private fun load(): ThemeConfig {
        val raw = prefs.getString(KEY, null) ?: return ThemeCatalog.defaultConfig()
        val parsed = runCatching {
            val o = JSONObject(raw)
            val base = ThemeCatalog.defaultConfig()
            ThemeConfig(
                presetId = o.optString("presetId", base.presetId),
                accent = o.optLong("accent", base.accent),
                accent2 = o.optLong("accent2", base.accent2),
                gradientEnabled = o.optBoolean("gradientEnabled", base.gradientEnabled),
                darkMode = o.optInt("darkMode", base.darkMode),
                glassAlpha = o.optDouble("glassAlpha", base.glassAlpha.toDouble()).toFloat(),
                cornerRadius = o.optDouble("cornerRadius", base.cornerRadius.toDouble()).toFloat(),
                backgroundDim = o.optDouble("backgroundDim", base.backgroundDim.toDouble()).toFloat(),
                fontScale = o.optDouble("fontScale", base.fontScale.toDouble()).toFloat(),
                backgroundUri = if (o.has("backgroundUri") && !o.isNull("backgroundUri")) o.optString("backgroundUri") else null,
                showBottomBar = o.optBoolean("showBottomBar", base.showBottomBar),
            )
        }.getOrElse { ThemeCatalog.defaultConfig() }
        // v1 -> v2: the old default followed the system dark theme, which turned the browser and
        // search pages dark on phones using night mode. Migrate "follow system" to light once;
        // anyone who explicitly picks dark later keeps it.
        if (prefs.getInt(KEY_THEME_VERSION, 1) < 2) {
            val migrated = if (parsed.darkMode == 0) parsed.copy(darkMode = 1) else parsed
            prefs.edit().putInt(KEY_THEME_VERSION, 2).apply()
            if (migrated != parsed) persist(migrated)
            return migrated
        }
        return parsed
    }

    private fun serialize(c: ThemeConfig): String = JSONObject()
        .put("presetId", c.presetId)
        .put("accent", c.accent)
        .put("accent2", c.accent2)
        .put("gradientEnabled", c.gradientEnabled)
        .put("darkMode", c.darkMode)
        .put("glassAlpha", c.glassAlpha.toDouble())
        .put("cornerRadius", c.cornerRadius.toDouble())
        .put("backgroundDim", c.backgroundDim.toDouble())
        .put("fontScale", c.fontScale.toDouble())
        .put("backgroundUri", c.backgroundUri ?: JSONObject.NULL)
        .put("showBottomBar", c.showBottomBar)
        .toString()

    private companion object {
        const val KEY = "theme_json"
        const val KEY_THEME_VERSION = "theme_version"
    }
}
