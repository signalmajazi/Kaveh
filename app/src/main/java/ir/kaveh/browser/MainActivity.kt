package ir.kaveh.browser

import android.content.Intent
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

        handleIntent(intent)

        setContent {
            KavehRoot(activity = this, tabs = tabs)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::tabs.isInitialized) handleIntent(intent)
    }

    /**
     * Links opened with Kaveh from other apps (VIEW) load directly; shared text that contains a
     * link (SEND) opens the link action menu first so the user chooses a tab or action.
     */
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val url = intent.dataString?.trim().orEmpty()
                if (url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("https://", ignoreCase = true)
                ) {
                    tabs.receiveExternalLink(url, showMenu = false)
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("text/", ignoreCase = true) == true) {
                    val url = extractUrl(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
                    if (url != null) tabs.receiveExternalLink(url, showMenu = true)
                }
            }
        }
    }

    private fun extractUrl(text: String): String? {
        if (text.isBlank()) return null
        val direct = Regex("https?://[^\\s<>\"']+").find(text)?.value
        if (!direct.isNullOrBlank()) {
            return direct.trimEnd('.', ',', ';', ')', ']', '}', '»', '،')
        }
        val bare = Regex("(?:^|\\s)((?:www\\.)?[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+(?:/[^\\s<>\"']*)?)")
            .find(text)?.groupValues?.getOrNull(1)
        if (!bare.isNullOrBlank() && bare.contains('.')) {
            val candidate = if (bare.startsWith("http", ignoreCase = true)) bare else "https://$bare"
            return candidate.trimEnd('.', ',', ';', ')', ']', '}', '»', '،')
        }
        return null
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
