package ir.kaveh.browser.browser

/**
 * قواعد حالت دسکتاپ، مثل «Request desktop site» کروم.
 *
 * WebView موبایل همیشه UA اندرویدی دارد. برای اینکه سایت‌ها واقعاً نمای دسکتاپ بدهند،
 * همان نسخهٔ Chromium خود WebView را داخل UA دسکتاپ می‌گذاریم و عرض viewport را هم
 * مثل کروم روی [VIEWPORT_WIDTH] قرار می‌دهیم.
 */
object DesktopMode {
    /** عرضی که کروم در حالت دسکتاپ به سایت‌های واکنش‌گرا می‌دهد. */
    const val VIEWPORT_WIDTH = 980

    private val CHROME_VERSION = Regex("Chrome/[\\d.]+")

    private const val FALLBACK_CHROME = "Chrome/126.0.0.0"

    /** UA دسکتاپ بر پایهٔ نسخهٔ واقعی Chromium موجود در [defaultUserAgent]. */
    fun userAgent(defaultUserAgent: String): String {
        val chrome = CHROME_VERSION.find(defaultUserAgent)?.value ?: FALLBACK_CHROME
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) $chrome Safari/537.36"
    }

    /** آیا این UA، UA دسکتاپ است (نه موبایل/اندروید)؟ */
    fun isDesktop(userAgent: String): Boolean {
        val mobile = Regex("Mobile|Android", RegexOption.IGNORE_CASE).containsMatchIn(userAgent)
        return !mobile
    }
}