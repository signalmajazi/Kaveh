package ir.kaveh.browser

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehRoot

class MainActivity : FragmentActivity() {

    private lateinit var tabs: TabManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tabs = TabManager(this)

        // Entering or leaving the Tor space closes every tab and wipes browsing state so the
        // two spaces never share pages, cookies or history.
        App.tor.onTurnedOn = { runOnUiThread { tabs.closeAllAndClear() } }
        App.tor.onTurnedOff = { runOnUiThread { tabs.closeAllAndClear() } }
        App.tor.onAppStart()

        setContent {
            KavehRoot(activity = this, tabs = tabs)
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            runCatching { App.tor.shutdown() }
            if (::tabs.isInitialized) {
                if (App.store.clearOnExit) {
                    runCatching { tabs.closeAllAndClear() }
                    App.store.clearHistory()
                } else {
                    runCatching { tabs.closeAll() }
                }
            }
        }
        super.onDestroy()
    }
}
