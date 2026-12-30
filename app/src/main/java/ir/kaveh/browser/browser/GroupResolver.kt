package ir.kaveh.browser.browser

/**
 * Decides which tab group a newly created tab joins.
 *
 * Like Chrome/Brave: a tab opened from inside a group (new tab button, a link opened in a new
 * tab, window.open, restored tab, etc.) stays in that same group instead of becoming ungrouped
 * or creating a fresh group. Private tabs never join a group.
 */
object GroupResolver {

    /**
     * @param isPrivate whether the new tab is a private/incognito tab.
     * @param explicitGroupId group requested by the caller (e.g. "open in new group", restore).
     * @param hasParent whether the tab is nested under another tab.
     * @param parentGroupId group of the parent tab, when the tab is nested under another tab.
     * @param activeGroupId group of the currently active tab.
     * @param existingGroups ids of groups that still exist.
     * @return the id of the group to join, or null for an ungrouped tab.
     */
    fun resolve(
        isPrivate: Boolean,
        explicitGroupId: String?,
        hasParent: Boolean,
        parentGroupId: String?,
        activeGroupId: String?,
        existingGroups: Collection<String>,
    ): String? {
        if (isPrivate) return null
        fun existing(gid: String?): String? = gid?.takeIf { it in existingGroups }
        val active = existing(activeGroupId)
        val explicit = existing(explicitGroupId)
        val parent = existing(parentGroupId)
        return when {
            // An explicit, still-existing group always wins (new group / saved group restore).
            explicit != null -> explicit
            // A stale explicit group falls back to the active tab's group so the tab is not
            // silently dropped out of the group the user is browsing in.
            explicitGroupId != null -> active
            // A tab nested under another tab follows its parent; if the parent is ungrouped the
            // child stays ungrouped as well (Chrome behaviour).
            hasParent -> parent
            else -> active
        }
    }
}
