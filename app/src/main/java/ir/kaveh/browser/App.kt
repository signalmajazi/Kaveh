package ir.kaveh.browser

import android.app.Application
import android.content.Context
import ir.kaveh.browser.billing.EntitlementRepository
import ir.kaveh.browser.data.BrowserStore
import ir.kaveh.browser.parental.ParentalRepository
import ir.kaveh.browser.tor.TorController
import ir.kaveh.browser.ui.theme.ThemeRepository

class KavehApp : Application() {
    override fun onCreate() {
        super.onCreate()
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
        store = BrowserStore(context.applicationContext)
        theme = ThemeRepository(context.applicationContext)
        tor = TorController(context.applicationContext)
        entitlement = EntitlementRepository(context.applicationContext)
        parental = ParentalRepository(context.applicationContext)
    }
}
