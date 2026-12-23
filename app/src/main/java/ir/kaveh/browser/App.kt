package ir.kaveh.browser

import android.app.Application
import android.content.Context
import android.webkit.WebView
import ir.kaveh.browser.billing.EntitlementRepository
import ir.kaveh.browser.data.BrowserStore
import ir.kaveh.browser.parental.ParentalRepository
import ir.kaveh.browser.tor.TorController
import ir.kaveh.browser.ui.theme.ThemeRepository

class KavehApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Never allow remote debugging of WebView contents in release builds.
        runCatching { WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG) }
        App.init(this)
    }
}

/**
 * Lightweight service locator. All browser data stays local; nothing is sent to a server
 * unless the user explicitly uses a server-backed feature (subscription redemption, AI, sync).
 */
object App {
    lateinit var store: BrowserStore
        private set
    lateinit var theme: ThemeRepository
        private set
    lateinit var tor: TorController
        private set
    lateinit var entitlement: EntitlementRepository
        private set
    lateinit var parental: ParentalRepository
        private set

    fun init(context: Context) {
        if (::store.isInitialized) return
        // Read the saved UI language before the store is built so first-run default names
        // (profile, quick links, engine labels) are created in the right language.
        runCatching {
            val app = context.applicationContext
            val profileId = app.getSharedPreferences("kaveh_profiles", Context.MODE_PRIVATE)
                .getString("active_profile", "default") ?: "default"
            val prefsName = if (profileId == "default") "kaveh_data" else "kaveh_data_$profileId"
            ir.kaveh.browser.ui.i18n.Strings.bootLanguage = app
                .getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .getString("language", "fa")
        }
        store = BrowserStore(context.applicationContext)
        theme = ThemeRepository(context.applicationContext)
        tor = TorController(context.applicationContext)
        entitlement = EntitlementRepository(context.applicationContext)
        parental = ParentalRepository(context.applicationContext)
    }
}
