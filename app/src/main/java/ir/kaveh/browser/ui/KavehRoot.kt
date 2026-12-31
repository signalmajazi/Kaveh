package ir.kaveh.browser.ui

import ir.kaveh.browser.ui.i18n.tr
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import ir.kaveh.browser.App
import ir.kaveh.browser.browser.LinkTarget
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.security.AppLockState
import ir.kaveh.browser.ui.screens.AdBlockStatsScreen
import ir.kaveh.browser.ui.screens.AiScreen
import ir.kaveh.browser.ui.screens.BookmarksScreen
import ir.kaveh.browser.ui.screens.BrowserScreen
import ir.kaveh.browser.ui.screens.DownloadsScreen
import ir.kaveh.browser.ui.screens.GroupScreen
import ir.kaveh.browser.ui.screens.HistoryScreen
import ir.kaveh.browser.ui.screens.HiddenProxyScreen
import ir.kaveh.browser.ui.screens.HomeScreen
import ir.kaveh.browser.ui.screens.LockScreen
import ir.kaveh.browser.ui.screens.ParentalScreen
import ir.kaveh.browser.ui.screens.PopularSitesScreen
import ir.kaveh.browser.ui.screens.ProfilesScreen
import ir.kaveh.browser.ui.screens.ReadingListScreen
import ir.kaveh.browser.ui.screens.SettingsScreen
import ir.kaveh.browser.ui.screens.SubscriptionScreen
import ir.kaveh.browser.ui.screens.SyncScreen
import ir.kaveh.browser.ui.screens.TabsScreen
import ir.kaveh.browser.ui.screens.ThemeStudioScreen
import ir.kaveh.browser.ui.theme.KavehBackground
import ir.kaveh.browser.ui.theme.KavehTheme
import ir.kaveh.browser.ui.theme.LocalKavehPalette

enum class KavehScreen {
    HOME,
    BROWSER,
    TABS,
    GROUP,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    READING_LIST,
    SETTINGS,
    APPEARANCE,
    SUBSCRIPTION,
    AI,
    PARENTAL,
    SYNC,
    PROFILES,
    AD_BLOCK_STATS,
    POPULAR_SITES,
    HIDDEN_PROXY,
}

class NavState {
    val stack = mutableStateListOf<KavehScreen>()

    var current by mutableStateOf(KavehScreen.HOME)

    /** Pre-filled question passed from smart search on the home screen to the AI screen. */
    var aiQuery by mutableStateOf("")

    /** Which tab group the dedicated [KavehScreen.GROUP] page is showing. */
    var groupId by mutableStateOf<String?>(null)

    /** Opens the dedicated page for a tab group (like Chrome's group view). */
    fun openGroup(id: String) {
        groupId = id
        if (current == KavehScreen.GROUP) return
        stack.add(current)
        current = KavehScreen.GROUP
    }

    fun go(screen: KavehScreen) {
        // Kaveh subscription is intentionally locked: tapping it must never open anything.
        if (screen == KavehScreen.SUBSCRIPTION) return
        if (screen == current) return
        stack.add(current)
        current = screen
    }

    fun back(): Boolean {
        if (stack.isEmpty()) return false
        current = stack.removeAt(stack.lastIndex)
        return true
    }

    fun home() {
        stack.clear()
        current = KavehScreen.HOME
    }

    /** Replaces the current screen without growing the back stack (used after unlock / setup). */
    fun replace(screen: KavehScreen) {
        current = screen
    }
}

@Composable
fun KavehRoot(activity: Activity, tabs: TabManager) {
    val config = App.theme.config
    // Reading the language here makes the whole tree recompose when the user switches FA/EN:
    // labels read through [tr] are plain functions (callable from click handlers), so the
    // language key is what drives the refresh.
    val language = App.store.language
    KavehTheme(config) {
        androidx.compose.runtime.key(language) {
        val nav = remember { NavState() }
        val store = App.store
        val palette = LocalKavehPalette.current
        val view = LocalView.current
        val fragmentActivity = activity as? FragmentActivity

        // Re-lock the app whenever it leaves the foreground (but not on rotation, which the
        // activity handles itself through configChanges).
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, store.lockEnabled) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && store.lockEnabled &&
                    !activity.isChangingConfigurations
                ) {
                    AppLockState.lock()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val appLocked = store.lockEnabled && !AppLockState.unlocked
        val activeIsPrivate = tabs.activeTab?.isPrivate == true

        // Links sent to Kaveh from other apps (share sheet or "open with") are consumed here.
        LaunchedEffect(tabs.pendingExternalLink) {
            val incoming = tabs.consumeExternalLink() ?: return@LaunchedEffect
            val (url, showMenu) = incoming
            tabs.capturePreview()
            if (showMenu) {
                // Shared links show the action menu first so the user chooses where to open them.
                tabs.showLinkMenu(LinkTarget(url = url, fromExternalApp = true))
            } else {
                val owner = tabs.activeTab
                if (owner?.isPrivate == true) {
                    tabs.newTab(url, isPrivate = true)
                } else {
                    // External links open ungrouped unless the user explicitly adds them to a group.
                    tabs.newTab(url)
                }
            }
            if (nav.current != KavehScreen.BROWSER) nav.go(KavehScreen.BROWSER)
        }

        // Leaving the private tab re-arms the private-tab lock for the next visit.
        LaunchedEffect(tabs.activeTabId) {
            if (tabs.activeTab?.isPrivate != true) {
                AppLockState.resetPrivate()
            }
        }

        val privateLocked = !appLocked && store.lockPrivateTabs && activeIsPrivate &&
            !AppLockState.privateUnlocked &&
            (nav.current == KavehScreen.BROWSER || nav.current == KavehScreen.TABS)

        // The browser's own toolbar is light in light mode (it paints under the status bar), so
        // its system icons stay dark there. Every other screen shows the themed backdrop behind
        // the status bar; with a photo/scene backdrop the top area is dimmed for white titles,
        // so the icons turn white too.
        val lightBars = when {
            nav.current == KavehScreen.BROWSER -> !palette.dark
            config.hasBackdrop -> false
            else -> !palette.dark
        }
        SideEffect {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }

        BackHandler(enabled = nav.stack.isNotEmpty() && !appLocked && !privateLocked) {
            nav.back()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            KavehBackground(config)
            when {
                appLocked -> {
                    LockScreen(
                        activity = fragmentActivity,
                        onUnlocked = {
                            AppLockState.unlock()
                            if (store.lockPrivateTabs && activeIsPrivate) {
                                AppLockState.unlockPrivate()
                            }
                        },
                    )
                }
                privateLocked -> {
                    LockScreen(
                        activity = fragmentActivity,
                        title = tr("تب ناشناس قفل است", "Private tabs are locked"),
                        subtitle = tr("برای دیدن تب‌های ناشناس، رمز یا اثر انگشت را وارد کنید.", "Enter your password or fingerprint to view private tabs."),
                        allowBiometric = store.biometricEnabled,
                        onUnlocked = { AppLockState.unlockPrivate() },
                    )
                }
                else -> when (nav.current) {
                    KavehScreen.HOME -> HomeScreen(nav = nav, tabs = tabs)
                    KavehScreen.BROWSER -> BrowserScreen(activity = activity, nav = nav, tabs = tabs)
                    KavehScreen.TABS -> TabsScreen(nav = nav, tabs = tabs)
                    KavehScreen.GROUP -> GroupScreen(nav = nav, tabs = tabs)
                    KavehScreen.BOOKMARKS -> BookmarksScreen(nav = nav, tabs = tabs)
                    KavehScreen.HISTORY -> HistoryScreen(nav = nav, tabs = tabs)
                    KavehScreen.DOWNLOADS -> DownloadsScreen(nav = nav)
                    KavehScreen.READING_LIST -> ReadingListScreen(nav = nav, tabs = tabs)
                    KavehScreen.SETTINGS -> SettingsScreen(nav = nav, tabs = tabs)
                    KavehScreen.APPEARANCE -> ThemeStudioScreen(nav = nav)
                    KavehScreen.SUBSCRIPTION -> SubscriptionScreen(nav = nav)
                    KavehScreen.AI -> AiScreen(nav = nav, tabs = tabs)
                    KavehScreen.PARENTAL -> ParentalScreen(nav = nav)
                    KavehScreen.SYNC -> SyncScreen(nav = nav)
                    KavehScreen.PROFILES -> ProfilesScreen(nav = nav, tabs = tabs)
                    KavehScreen.AD_BLOCK_STATS -> AdBlockStatsScreen(nav = nav)
                    KavehScreen.POPULAR_SITES -> PopularSitesScreen(nav = nav, tabs = tabs)
                    KavehScreen.HIDDEN_PROXY -> HiddenProxyScreen(nav = nav)
                }
            }
        }
        }
    }
}
