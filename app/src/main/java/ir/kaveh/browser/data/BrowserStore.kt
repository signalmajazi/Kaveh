package ir.kaveh.browser.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.security.PinHasher
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local, on-device browser data. Everything here is stored in SharedPreferences as JSON;
 * nothing leaves the device. Cloud sync is a separate, explicitly opt-in paid feature.
 */
class BrowserStore(context: Context) {

    private val appContext = context.applicationContext
    private val profilePrefs = appContext.getSharedPreferences("kaveh_profiles", Context.MODE_PRIVATE)

    val profiles = mutableStateListOf<Profile>()

    var activeProfileId by mutableStateOf(profilePrefs.getString(KEY_ACTIVE_PROFILE, DEFAULT_PROFILE_ID) ?: DEFAULT_PROFILE_ID)
        private set

    private var prefs = openDataPrefs(activeProfileId)

    val bookmarks = mutableStateListOf<Bookmark>()
    val history = mutableStateListOf<HistoryEntry>()
    val quickLinks = mutableStateListOf<QuickLink>()
    val downloads = mutableStateListOf<DownloadItem>()
    val readingList = mutableStateListOf<ReadingItem>()
    val customEngines = mutableStateListOf<SearchEngine>()
    /** User star ratings keyed by site host (1..5); saved on device so they never get lost. */
    val siteRatings = mutableStateMapOf<String, Int>()

    /** UI/app language: "fa" (default, RTL) or "en" (LTR). */
    var language by mutableStateOf(prefs.getString(KEY_LANGUAGE, "fa") ?: "fa")
        private set
    var shortcutsCollapsed by mutableStateOf(prefs.getBoolean(KEY_SHORTCUTS_COLLAPSED, false))
        private set
    /** A site the user picked to highlight as a story in the tab switcher. */
    var highlightUrl by mutableStateOf(prefs.getString(KEY_HIGHLIGHT_URL, "") ?: "")
        private set
    var highlightTitle by mutableStateOf(prefs.getString(KEY_HIGHLIGHT_TITLE, "") ?: "")
        private set
    /** True when the saved lock secret contains letters/symbols (so the lock opens in text mode). */
    var pinUsesText by mutableStateOf(prefs.getBoolean(KEY_PIN_TEXT, false))
        private set
    /** Account email entered in the sync/account panel (Google-style email + code step). */
    var accountEmail by mutableStateOf(prefs.getString(KEY_ACCOUNT_EMAIL, "") ?: "")
        private set
    var accountVerified by mutableStateOf(prefs.getBoolean(KEY_ACCOUNT_VERIFIED, false))

    /** Admin panel: optional custom ad banner (used when ads are enabled). */
    var adBannerTitle by mutableStateOf(prefs.getString(KEY_AD_BANNER_TITLE, "") ?: "")
    var adBannerUrl by mutableStateOf(prefs.getString(KEY_AD_BANNER_URL, "") ?: "")

    /** Admin panel: AI relay endpoint / system instructions; empty means app build defaults. */
    var aiBaseUrl by mutableStateOf(prefs.getString(KEY_AI_BASE_URL, "") ?: "")
    var aiSystemPrompt by mutableStateOf(prefs.getString(KEY_AI_SYSTEM_PROMPT, "") ?: "")
        private set

    var searchEngineId by mutableStateOf(prefs.getString(KEY_SEARCH_ENGINE, "google") ?: "google")
        private set
    var adsEnabled by mutableStateOf(prefs.getBoolean(KEY_ADS_ENABLED, false))
        private set
    var adBlockEnabled by mutableStateOf(prefs.getBoolean(KEY_ADBLOCK, true))
        private set
    var saveHistory by mutableStateOf(prefs.getBoolean(KEY_SAVE_HISTORY, true))
        private set
    var clearOnExit by mutableStateOf(prefs.getBoolean(KEY_CLEAR_ON_EXIT, false))
        private set
    var dataSaver by mutableStateOf(prefs.getBoolean(KEY_DATA_SAVER, false))
        private set
    var desktopMode by mutableStateOf(prefs.getBoolean(KEY_DESKTOP_MODE, false))
        private set
    var lockEnabled by mutableStateOf(prefs.getBoolean(KEY_LOCK_ENABLED, false))
        private set
    var biometricEnabled by mutableStateOf(prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false))
        private set
    var lockPrivateTabs by mutableStateOf(prefs.getBoolean(KEY_LOCK_PRIVATE_TABS, false))
        private set
    var linkMenuPreview by mutableStateOf(prefs.getBoolean(KEY_LINK_MENU_PREVIEW, true))
        private set
    var linkMenuImageActions by mutableStateOf(prefs.getBoolean(KEY_LINK_MENU_IMAGE, true))
        private set
    var linkMenuOpenInBackground by mutableStateOf(prefs.getBoolean(KEY_LINK_MENU_BACKGROUND, false))
        private set
    var blockThirdPartyCookies by mutableStateOf(prefs.getBoolean(KEY_THIRD_PARTY_COOKIES, true))
        private set
    var darkPages by mutableStateOf(prefs.getBoolean(KEY_DARK_PAGES, false))
        private set
    private var pinSalt: String = prefs.getString(KEY_PIN_SALT, "") ?: ""
    private var pinHash: String = prefs.getString(KEY_PIN_HASH, "") ?: ""

    init {
        loadProfiles()
        loadAll()
    }

    // ---------------------------------------------------------------- profiles

    private fun openDataPrefs(profileId: String) = appContext.getSharedPreferences(
        if (profileId == DEFAULT_PROFILE_ID) "kaveh_data" else "kaveh_data_$profileId",
        Context.MODE_PRIVATE,
    )

    private fun loadProfiles() {
        profiles.clear()
        runCatching {
            val arr = JSONArray(profilePrefs.getString(KEY_PROFILES, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                profiles.add(
                    Profile(
                        o.optString("id"),
                        o.optString("name"),
                        o.optInt("colorIndex"),
                    ),
                )
            }
        }
        if (profiles.none { it.id == DEFAULT_PROFILE_ID }) {
            profiles.add(0, Profile(DEFAULT_PROFILE_ID, "پیش‌فرض", 0))
        }
        if (profiles.none { it.id == activeProfileId }) {
            activeProfileId = DEFAULT_PROFILE_ID
            profilePrefs.edit().putString(KEY_ACTIVE_PROFILE, activeProfileId).apply()
        }
        prefs = openDataPrefs(activeProfileId)
        persistProfiles()
    }

    private fun persistProfiles() {
        val arr = JSONArray()
        profiles.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("colorIndex", it.colorIndex))
        }
        profilePrefs.edit()
            .putString(KEY_PROFILES, arr.toString())
            .putString(KEY_ACTIVE_PROFILE, activeProfileId)
            .apply()
    }

    fun addProfile(name: String): Profile {
        val clean = name.trim().ifBlank { "پروفایل ${profiles.size + 1}" }
        val profile = Profile("p-${System.currentTimeMillis()}", clean, profiles.size % 8)
        profiles.add(profile)
        persistProfiles()
        return profile
    }

    fun switchProfile(id: String) {
        if (profiles.none { it.id == id }) return
        if (id == activeProfileId) return
        activeProfileId = id
        profilePrefs.edit().putString(KEY_ACTIVE_PROFILE, id).apply()
        prefs = openDataPrefs(id)
        reloadFromPrefs()
    }

    fun deleteProfile(id: String) {
        if (id == DEFAULT_PROFILE_ID) return
        if (profiles.none { it.id == id }) return
        profiles.removeAll { it.id == id }
        appContext.getSharedPreferences("kaveh_data_$id", Context.MODE_PRIVATE).edit().clear().apply()
        if (activeProfileId == id) {
            activeProfileId = DEFAULT_PROFILE_ID
            prefs = openDataPrefs(activeProfileId)
            reloadFromPrefs()
        }
        persistProfiles()
    }

    private fun reloadFromPrefs() {
        bookmarks.clear()
        history.clear()
        quickLinks.clear()
        downloads.clear()
        readingList.clear()
        customEngines.clear()
        siteRatings.clear()
        language = prefs.getString(KEY_LANGUAGE, "fa") ?: "fa"
        shortcutsCollapsed = prefs.getBoolean(KEY_SHORTCUTS_COLLAPSED, false)
        highlightUrl = prefs.getString(KEY_HIGHLIGHT_URL, "") ?: ""
        highlightTitle = prefs.getString(KEY_HIGHLIGHT_TITLE, "") ?: ""
        pinUsesText = prefs.getBoolean(KEY_PIN_TEXT, false)
        accountEmail = prefs.getString(KEY_ACCOUNT_EMAIL, "") ?: ""
        accountVerified = prefs.getBoolean(KEY_ACCOUNT_VERIFIED, false)
        searchEngineId = prefs.getString(KEY_SEARCH_ENGINE, "google") ?: "google"
        adsEnabled = prefs.getBoolean(KEY_ADS_ENABLED, false)
        adBlockEnabled = prefs.getBoolean(KEY_ADBLOCK, true)
        saveHistory = prefs.getBoolean(KEY_SAVE_HISTORY, true)
        clearOnExit = prefs.getBoolean(KEY_CLEAR_ON_EXIT, false)
        dataSaver = prefs.getBoolean(KEY_DATA_SAVER, false)
        desktopMode = prefs.getBoolean(KEY_DESKTOP_MODE, false)
        lockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false)
        biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        lockPrivateTabs = prefs.getBoolean(KEY_LOCK_PRIVATE_TABS, false)
        linkMenuPreview = prefs.getBoolean(KEY_LINK_MENU_PREVIEW, true)
        linkMenuImageActions = prefs.getBoolean(KEY_LINK_MENU_IMAGE, true)
        linkMenuOpenInBackground = prefs.getBoolean(KEY_LINK_MENU_BACKGROUND, false)
        blockThirdPartyCookies = prefs.getBoolean(KEY_THIRD_PARTY_COOKIES, true)
        darkPages = prefs.getBoolean(KEY_DARK_PAGES, false)
        pinSalt = prefs.getString(KEY_PIN_SALT, "") ?: ""
        pinHash = prefs.getString(KEY_PIN_HASH, "") ?: ""
        loadAll()
    }


    // ---------------------------------------------------------------- backup

    fun backupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("bookmarks", JSONArray().also { arr ->
            bookmarks.forEach {
                arr.put(JSONObject().put("title", it.title).put("url", it.url).put("addedAt", it.addedAt))
            }
        })
        root.put("history", JSONArray().also { arr ->
            history.forEach {
                arr.put(JSONObject().put("title", it.title).put("url", it.url).put("visitedAt", it.visitedAt))
            }
        })
        root.put("quickLinks", JSONArray().also { arr ->
            quickLinks.forEach {
                arr.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("title", it.title)
                        .put("url", it.url)
                        .put("colorIndex", it.colorIndex),
                )
            }
        })
        root.put("readingList", JSONArray().also { arr ->
            readingList.forEach {
                arr.put(JSONObject().put("title", it.title).put("url", it.url).put("addedAt", it.addedAt))
            }
        })
        root.put("siteRatings", JSONObject().also { obj ->
            siteRatings.forEach { (key, stars) -> obj.put(key, stars) }
        })
        return root.toString()
    }

    /** Restores a decrypted backup into the active profile. Returns the number of restored rows. */
    fun restoreBackupJson(raw: String): Int {
        val root = JSONObject(raw)
        val restoredBookmarks = mutableListOf<Bookmark>()
        val restoredHistory = mutableListOf<HistoryEntry>()
        val restoredQuick = mutableListOf<QuickLink>()
        val restoredReading = mutableListOf<ReadingItem>()
        runCatching {
            val arr = root.optJSONArray("bookmarks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                if (url.isNotBlank()) {
                    restoredBookmarks.add(
                        Bookmark(o.optString("title"), url, o.optLong("addedAt")),
                    )
                }
            }
        }
        runCatching {
            val arr = root.optJSONArray("history") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                if (url.isNotBlank()) {
                    restoredHistory.add(
                        HistoryEntry(o.optString("title"), url, o.optLong("visitedAt")),
                    )
                }
            }
        }
        runCatching {
            val arr = root.optJSONArray("quickLinks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                if (url.isNotBlank()) {
                    restoredQuick.add(
                        QuickLink(
                            o.optString("id").ifBlank { "q-restored-$i" },
                            o.optString("title"),
                            url,
                            o.optInt("colorIndex"),
                        ),
                    )
                }
            }
        }
        runCatching {
            val arr = root.optJSONArray("readingList") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                if (url.isNotBlank()) {
                    restoredReading.add(
                        ReadingItem(o.optString("title"), url, o.optLong("addedAt")),
                    )
                }
            }
        }
        if (restoredBookmarks.isEmpty() && restoredHistory.isEmpty() && restoredQuick.isEmpty() &&
            restoredReading.isEmpty()
        ) {
            throw IllegalArgumentException("فایل پشتیبان داده‌ای برای بازیابی ندارد.")
        }
        bookmarks.clear(); bookmarks.addAll(restoredBookmarks)
        history.clear(); history.addAll(restoredHistory)
        quickLinks.clear(); if (restoredQuick.isNotEmpty()) quickLinks.addAll(restoredQuick) else quickLinks.addAll(defaultQuickLinks())
        readingList.clear(); readingList.addAll(restoredReading)
        runCatching {
            val ratings = root.optJSONObject("siteRatings") ?: return@runCatching
            siteRatings.clear()
            val keys = ratings.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val stars = ratings.optInt(key, 0)
                if (key.isNotBlank() && stars in 1..5) siteRatings[key] = stars
            }
            persistSiteRatings()
        }
        persistBookmarks(); persistHistory(); persistQuickLinks(); persistReadingList()
        return restoredBookmarks.size + restoredHistory.size + restoredQuick.size + restoredReading.size
    }

    // ---------------------------------------------------------------- search engine

    fun allEngines(): List<SearchEngine> = SEARCH_ENGINES + customEngines

    fun searchEngine(): SearchEngine =
        allEngines().firstOrNull { it.id == searchEngineId } ?: SEARCH_ENGINES.first()

    fun setSearchEngine(id: String) {
        if (allEngines().none { it.id == id }) return
        searchEngineId = id
        prefs.edit().putString(KEY_SEARCH_ENGINE, id).apply()
    }

    /** Adds a user-defined search engine and selects it. Returns null if the template is invalid. */
    fun addCustomSearchEngine(name: String, template: String): SearchEngine? {
        val id = "custom-${System.currentTimeMillis()}"
        val engine = CustomSearchEngines.build(id, name, template) ?: return null
        customEngines.add(engine)
        persistCustomEngines()
        setSearchEngine(id)
        return engine
    }

    fun removeCustomSearchEngine(id: String) {
        if (customEngines.none { it.id == id }) return
        customEngines.removeAll { it.id == id }
        persistCustomEngines()
        if (searchEngineId == id) {
            setSearchEngine(SEARCH_ENGINES.first().id)
        }
    }

    // ---------------------------------------------------------------- settings toggles

    fun updateAdsEnabled(value: Boolean) {
        adsEnabled = value
        prefs.edit().putBoolean(KEY_ADS_ENABLED, value).apply()
    }

    fun updateAdBlockEnabled(value: Boolean) {
        adBlockEnabled = value
        prefs.edit().putBoolean(KEY_ADBLOCK, value).apply()
    }

    fun updateSaveHistory(value: Boolean) {
        saveHistory = value
        prefs.edit().putBoolean(KEY_SAVE_HISTORY, value).apply()
    }

    fun updateClearOnExit(value: Boolean) {
        clearOnExit = value
        prefs.edit().putBoolean(KEY_CLEAR_ON_EXIT, value).apply()
    }

    fun updateDataSaver(value: Boolean) {
        dataSaver = value
        prefs.edit().putBoolean(KEY_DATA_SAVER, value).apply()
    }

    fun updateDesktopMode(value: Boolean) {
        desktopMode = value
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, value).apply()
    }

    fun updateLinkMenuPreview(value: Boolean) {
        linkMenuPreview = value
        prefs.edit().putBoolean(KEY_LINK_MENU_PREVIEW, value).apply()
    }

    fun updateLinkMenuImageActions(value: Boolean) {
        linkMenuImageActions = value
        prefs.edit().putBoolean(KEY_LINK_MENU_IMAGE, value).apply()
    }

    fun updateLinkMenuOpenInBackground(value: Boolean) {
        linkMenuOpenInBackground = value
        prefs.edit().putBoolean(KEY_LINK_MENU_BACKGROUND, value).apply()
    }

    /** When on, third-party cookies are rejected in every WebView (cross-site tracking protection). */
    fun updateBlockThirdPartyCookies(value: Boolean) {
        blockThirdPartyCookies = value
        prefs.edit().putBoolean(KEY_THIRD_PARTY_COOKIES, value).apply()
    }

    /** When on, light web pages are rendered with the system's dark rendering. */
    fun updateDarkPages(value: Boolean) {
        darkPages = value
        prefs.edit().putBoolean(KEY_DARK_PAGES, value).apply()
    }

    /** Switches the app language between Persian ("fa") and English ("en"). */
    fun updateLanguage(value: String) {
        val clean = if (value == "en") "en" else "fa"
        language = clean
        prefs.edit().putString(KEY_LANGUAGE, clean).apply()
    }

    fun updateShortcutsCollapsed(value: Boolean) {
        shortcutsCollapsed = value
        prefs.edit().putBoolean(KEY_SHORTCUTS_COLLAPSED, value).apply()
    }

    // ---------------------------------------------------------------- site stars & highlight

    private fun siteKey(url: String): String = UrlUtils.hostOf(url)?.lowercase().orEmpty().ifBlank { url.trim() }

    /** Saves a star rating (1..5) for the site or clears it when [stars] is 0. */
    fun rateSite(url: String, stars: Int) {
        val key = siteKey(url)
        if (key.isBlank()) return
        if (stars <= 0) siteRatings.remove(key) else siteRatings[key] = stars.coerceIn(1, 5)
        persistSiteRatings()
    }

    fun siteRating(url: String): Int = siteRatings[siteKey(url)] ?: 0

    fun setHighlight(url: String, title: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        highlightUrl = cleanUrl
        highlightTitle = title.trim().ifBlank { UrlUtils.hostOf(cleanUrl) ?: cleanUrl }
        prefs.edit()
            .putString(KEY_HIGHLIGHT_URL, highlightUrl)
            .putString(KEY_HIGHLIGHT_TITLE, highlightTitle)
            .apply()
    }

    fun clearHighlight() {
        highlightUrl = ""
        highlightTitle = ""
        prefs.edit().putString(KEY_HIGHLIGHT_URL, "").putString(KEY_HIGHLIGHT_TITLE, "").apply()
    }

    // ---------------------------------------------------------------- account (panel / sync)

    /** Step 1 of the Google-style sign-in: remember the email and wait for the code. */
    fun updateAccountEmail(email: String) {
        accountEmail = email.trim()
        accountVerified = false
        prefs.edit()
            .putString(KEY_ACCOUNT_EMAIL, accountEmail)
            .putBoolean(KEY_ACCOUNT_VERIFIED, false)
            .apply()
    }

    fun updateAccountVerified(value: Boolean) {
        accountVerified = value
        prefs.edit().putBoolean(KEY_ACCOUNT_VERIFIED, value).apply()
    }

    fun signOutAccount() {
        accountEmail = ""
        accountVerified = false
        prefs.edit()
            .putString(KEY_ACCOUNT_EMAIL, "")
            .putBoolean(KEY_ACCOUNT_VERIFIED, false)
            .apply()
    }

    /** Saves the ad banner managed from the admin panel. */
    fun updateAdBanner(title: String, url: String) {
        adBannerTitle = title.trim()
        adBannerUrl = url.trim()
        prefs.edit()
            .putString(KEY_AD_BANNER_TITLE, adBannerTitle)
            .putString(KEY_AD_BANNER_URL, adBannerUrl)
            .apply()
    }

    /** Saves the AI relay endpoint and system instructions managed from the admin panel. */
    fun updateAiSettings(baseUrl: String, prompt: String) {
        aiBaseUrl = baseUrl.trim()
        aiSystemPrompt = prompt.trim()
        prefs.edit()
            .putString(KEY_AI_BASE_URL, aiBaseUrl)
            .putString(KEY_AI_SYSTEM_PROMPT, aiSystemPrompt)
            .apply()
    }

    // ---------------------------------------------------------------- app lock (PIN + fingerprint)

    /** Saves a new lock secret (hashed with a fresh salt) and enables the lock. */
    fun setPin(pin: String) {
        val clean = PinHasher.normalizeOrNull(pin) ?: return
        pinSalt = PinHasher.generateSalt()
        pinHash = PinHasher.hash(clean, pinSalt)
        pinUsesText = !PinHasher.isNumericOnly(clean)
        lockEnabled = true
        prefs.edit()
            .putString(KEY_PIN_SALT, pinSalt)
            .putString(KEY_PIN_HASH, pinHash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putBoolean(KEY_PIN_TEXT, pinUsesText)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        if (!lockEnabled) return true
        return PinHasher.verify(pin, pinSalt, pinHash)
    }

    /** Changes the PIN after checking the current one. */
    fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        val clean = PinHasher.normalizeOrNull(newPin) ?: return false
        setPin(clean)
        return true
    }

    /** Turns the lock off after checking the current PIN. */
    fun disableLock(currentPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        lockEnabled = false
        biometricEnabled = false
        lockPrivateTabs = false
        pinUsesText = false
        pinSalt = ""
        pinHash = ""
        prefs.edit()
            .putString(KEY_PIN_SALT, "")
            .putString(KEY_PIN_HASH, "")
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_PIN_TEXT, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .putBoolean(KEY_LOCK_PRIVATE_TABS, false)
            .apply()
        return true
    }

    fun updateBiometricEnabled(value: Boolean) {
        if (value && !lockEnabled) return
        biometricEnabled = value
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply()
    }

    fun updateLockPrivateTabs(value: Boolean) {
        lockPrivateTabs = value && lockEnabled
        prefs.edit().putBoolean(KEY_LOCK_PRIVATE_TABS, lockPrivateTabs).apply()
    }

    // ---------------------------------------------------------------- bookmarks

    fun isBookmarked(url: String): Boolean = bookmarks.any { it.url == url }

    fun addBookmark(title: String, url: String) {
        if (url.isBlank() || isBookmarked(url)) return
        bookmarks.add(0, Bookmark(title.ifBlank { url }, url))
        persistBookmarks()
    }

    fun removeBookmark(url: String) {
        bookmarks.removeAll { it.url == url }
        persistBookmarks()
    }

    // ---------------------------------------------------------------- reading list

    fun isInReadingList(url: String): Boolean = readingList.any { it.url == url }

    fun addReadingItem(title: String, url: String) {
        if (url.isBlank() || isInReadingList(url)) return
        readingList.add(0, ReadingItem(title.ifBlank { url }, url))
        persistReadingList()
    }

    fun removeReadingItem(url: String) {
        readingList.removeAll { it.url == url }
        persistReadingList()
    }

    fun clearReadingList() {
        readingList.clear()
        persistReadingList()
    }

    // ---------------------------------------------------------------- history

    fun addHistory(title: String, url: String) {
        if (!saveHistory) return
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        history.removeAll { it.url == url }
        history.add(0, HistoryEntry(title.ifBlank { url }, url))
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        persistHistory()
    }

    fun removeHistory(url: String) {
        history.removeAll { it.url == url }
        persistHistory()
    }

    fun clearHistory() {
        history.clear()
        persistHistory()
    }

    // ---------------------------------------------------------------- quick links (home shortcuts)

    fun addQuickLink(title: String, url: String) {
        if (url.isBlank()) return
        val id = "q-${System.currentTimeMillis()}"
        quickLinks.add(QuickLink(id, title.ifBlank { url }, url, quickLinks.size % 8))
        persistQuickLinks()
    }

    fun removeQuickLink(id: String) {
        quickLinks.removeAll { it.id == id }
        persistQuickLinks()
    }

    fun resetQuickLinks() {
        quickLinks.clear()
        quickLinks.addAll(defaultQuickLinks())
        persistQuickLinks()
    }

    // ---------------------------------------------------------------- downloads

    fun addDownload(item: DownloadItem) {
        downloads.removeAll { it.id == item.id }
        downloads.add(0, item)
        while (downloads.size > MAX_DOWNLOADS) downloads.removeAt(downloads.lastIndex)
        persistDownloads()
    }

    /** Marks a download as finished with its final path, size and MIME type. */
    fun completeDownload(id: Long, localPath: String, sizeBytes: Long, mimeType: String) {
        val index = downloads.indexOfFirst { it.id == id }
        if (index < 0) return
        val old = downloads[index]
        downloads[index] = old.copy(
            localPath = localPath,
            sizeBytes = if (sizeBytes > 0) sizeBytes else old.sizeBytes,
            mimeType = mimeType.ifBlank { old.mimeType },
            status = DownloadItem.STATUS_DONE,
        )
        persistDownloads()
    }

    fun failDownload(id: Long) {
        val index = downloads.indexOfFirst { it.id == id }
        if (index < 0) return
        downloads[index] = downloads[index].copy(status = DownloadItem.STATUS_FAILED)
        persistDownloads()
    }

    fun removeDownload(id: Long) {
        downloads.removeAll { it.id == id }
        persistDownloads()
    }

    fun clearDownloads() {
        downloads.clear()
        persistDownloads()
    }

    // ---------------------------------------------------------------- persistence

    private fun loadAll() {
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_BOOKMARKS, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                bookmarks.add(Bookmark(o.optString("title"), o.optString("url"), o.optLong("addedAt")))
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_HISTORY, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                history.add(HistoryEntry(o.optString("title"), o.optString("url"), o.optLong("visitedAt")))
            }
        }
        runCatching {
            val raw = prefs.getString(KEY_QUICK_LINKS, null)
            if (raw == null) {
                quickLinks.addAll(defaultQuickLinks())
            } else {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    quickLinks.add(
                        QuickLink(
                            o.optString("id"),
                            o.optString("title"),
                            o.optString("url"),
                            o.optInt("colorIndex"),
                        ),
                    )
                }
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_DOWNLOADS, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                downloads.add(
                    DownloadItem(
                        o.optLong("id"),
                        o.optString("fileName"),
                        o.optString("url"),
                        o.optLong("startedAt"),
                        o.optLong("sizeBytes"),
                        o.optString("mimeType"),
                        o.optString("localPath"),
                        o.optString("status").ifBlank { DownloadItem.STATUS_DONE },
                    ),
                )
            }
        }
        runCatching {
            siteRatings.clear()
            val obj = JSONObject(prefs.getString(KEY_SITE_RATINGS, "{}") ?: "{}")
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val stars = obj.optInt(key, 0)
                if (key.isNotBlank() && stars in 1..5) siteRatings[key] = stars
            }
        }
        runCatching {
            readingList.clear()
            val arr = JSONArray(prefs.getString(KEY_READING_LIST, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val url = o.optString("url")
                if (url.isNotBlank()) {
                    readingList.add(ReadingItem(o.optString("title"), url, o.optLong("addedAt")))
                }
            }
        }
        runCatching {
            customEngines.clear()
            val arr = JSONArray(prefs.getString(KEY_CUSTOM_ENGINES, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val searchUrl = o.optString("searchUrl")
                if (searchUrl.contains("%s")) {
                    customEngines.add(
                        SearchEngine(
                            o.optString("id").ifBlank { "custom-$i" },
                            o.optString("name").ifBlank { "موتور سفارشی" },
                            searchUrl,
                            o.optString("homeUrl"),
                        ),
                    )
                }
            }
        }
    }

    private fun persistCustomEngines() {
        val arr = JSONArray()
        customEngines.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("searchUrl", it.searchUrl)
                    .put("homeUrl", it.homeUrl),
            )
        }
        prefs.edit().putString(KEY_CUSTOM_ENGINES, arr.toString()).apply()
    }

    private fun persistBookmarks() {
        val arr = JSONArray()
        bookmarks.forEach {
            arr.put(JSONObject().put("title", it.title).put("url", it.url).put("addedAt", it.addedAt))
        }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    private fun persistHistory() {
        val arr = JSONArray()
        history.forEach {
            arr.put(JSONObject().put("title", it.title).put("url", it.url).put("visitedAt", it.visitedAt))
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun persistQuickLinks() {
        val arr = JSONArray()
        quickLinks.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("url", it.url)
                    .put("colorIndex", it.colorIndex),
            )
        }
        prefs.edit().putString(KEY_QUICK_LINKS, arr.toString()).apply()
    }

    private fun persistDownloads() {
        val arr = JSONArray()
        downloads.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("fileName", it.fileName)
                    .put("url", it.url)
                    .put("startedAt", it.startedAt)
                    .put("sizeBytes", it.sizeBytes)
                    .put("mimeType", it.mimeType)
                    .put("localPath", it.localPath)
                    .put("status", it.status),
            )
        }
        prefs.edit().putString(KEY_DOWNLOADS, arr.toString()).apply()
    }

    private fun persistSiteRatings() {
        val obj = JSONObject()
        siteRatings.forEach { (key, stars) -> obj.put(key, stars) }
        prefs.edit().putString(KEY_SITE_RATINGS, obj.toString()).apply()
    }

    private fun persistReadingList() {
        val arr = JSONArray()
        readingList.forEach {
            arr.put(JSONObject().put("title", it.title).put("url", it.url).put("addedAt", it.addedAt))
        }
        prefs.edit().putString(KEY_READING_LIST, arr.toString()).apply()
    }

    private fun defaultQuickLinks(): List<QuickLink> = listOf(
        QuickLink("q1", "دیجی‌کالا", "https://www.digikala.com", 0),
        QuickLink("q2", "آپارات", "https://www.aparat.com", 1),
        QuickLink("q3", "ورزش سه", "https://www.varzesh3.com", 2),
        QuickLink("q4", "ویکی‌پدیا", "https://fa.wikipedia.org", 3),
        QuickLink("q5", "گیت‌هاب", "https://github.com", 4),
        QuickLink("q6", "گوگل", "https://www.google.com", 5),
    )

    private companion object {
        const val DEFAULT_PROFILE_ID = "default"
        const val KEY_PROFILES = "profiles_json"
        const val KEY_ACTIVE_PROFILE = "active_profile"
        const val KEY_SEARCH_ENGINE = "search_engine"
        const val KEY_CUSTOM_ENGINES = "custom_search_engines_json"
        const val KEY_ADS_ENABLED = "ads_enabled"
        const val KEY_ADBLOCK = "adblock"
        const val KEY_SAVE_HISTORY = "save_history"
        const val KEY_CLEAR_ON_EXIT = "clear_on_exit"
        const val KEY_DATA_SAVER = "data_saver"
        const val KEY_DESKTOP_MODE = "desktop_mode"
        const val KEY_LOCK_ENABLED = "lock_enabled"
        const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        const val KEY_LOCK_PRIVATE_TABS = "lock_private_tabs"
        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_BOOKMARKS = "bookmarks_json"
        const val KEY_HISTORY = "history_json"
        const val KEY_QUICK_LINKS = "quick_links_json"
        const val KEY_DOWNLOADS = "downloads_json"
        const val KEY_READING_LIST = "reading_list_json"
        const val KEY_LINK_MENU_PREVIEW = "link_menu_preview"
        const val KEY_LINK_MENU_IMAGE = "link_menu_image"
        const val KEY_LINK_MENU_BACKGROUND = "link_menu_background"
        const val KEY_THIRD_PARTY_COOKIES = "block_third_party_cookies"
        const val KEY_DARK_PAGES = "dark_pages"
        const val KEY_LANGUAGE = "language"
        const val KEY_SHORTCUTS_COLLAPSED = "shortcuts_collapsed"
        const val KEY_HIGHLIGHT_URL = "highlight_url"
        const val KEY_HIGHLIGHT_TITLE = "highlight_title"
        const val KEY_SITE_RATINGS = "site_ratings_json"
        const val KEY_PIN_TEXT = "pin_uses_text"
        const val KEY_ACCOUNT_EMAIL = "account_email"
        const val KEY_ACCOUNT_VERIFIED = "account_verified"
        const val KEY_AD_BANNER_TITLE = "ad_banner_title"
        const val KEY_AD_BANNER_URL = "ad_banner_url"
        const val KEY_AI_BASE_URL = "ai_base_url"
        const val KEY_AI_SYSTEM_PROMPT = "ai_system_prompt"
        const val MAX_HISTORY = 300
        const val MAX_DOWNLOADS = 100
    }
}
