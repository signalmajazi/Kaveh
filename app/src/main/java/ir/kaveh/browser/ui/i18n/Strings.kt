package ir.kaveh.browser.ui.i18n

import ir.kaveh.browser.App

/**
 * Tiny two-language helper. Persian is the default; when the user switches the app to English
 * every label that calls [t] / [tr] returns the English text and the layout flips to LTR.
 *
 * [tr] is a plain function on purpose: it is called from click handlers and helper functions as
 * well as from composables. Recomposition on a language switch is driven by reading
 * `App.store.language` in [ir.kaveh.browser.ui.KavehRoot] (the whole screen tree is keyed by it).
 * Keeping it as a plain function avoids a heavy resource pipeline and works in unit tests.
 */
object Strings {
    val isEnglish: Boolean
        get() = App.store.language == "en"

    fun t(fa: String, en: String): String = if (isEnglish) en else fa
}

fun tr(fa: String, en: String): String = if (App.store.language == "en") en else fa
