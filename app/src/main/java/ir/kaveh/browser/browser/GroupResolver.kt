package ir.kaveh.browser.browser

/**
 * Decides which tab group a newly created tab joins.
 *
 * Chrome/Brave behaviour: a brand-new tab is ungrouped by default and only joins a group when
 * the caller explicitly asks for one ("add tab to new/existing group", "new tab in group",
 * restoring a closed tab of a group). A tab opened from a grouped tab (target=_blank,
 * window.open, "open link in new tab") follows its parent tab's group, and a nested tab of an
 * ungrouped parent stays ungrouped. Merely having a grouped tab active NEVER pulls a new tab
 * into that group. Private tabs never join a group.
 *
 * `null` is the equivalent of Chrome's TAB_GROUP_ID_NONE.
 */
object GroupResolver {

    /**
     * @param isPrivate whether the new tab is a private/incognito tab.
     * @param explicitGroupId group requested by the caller (e.g. "open in new group", gallery add).
     * @param hasParent whether the tab is nested under another tab.
     * @param parentGroupId group of the parent tab, when the tab is nested under another tab.
     * @param existingGroups ids of groups that still exist.
     * @return the id of the group to join, or null for an ungrouped tab.
     */
    fun resolve(
        isPrivate: Boolean,
        explicitGroupId: String?,
        hasParent: Boolean,
        parentGroupId: String?,
        existingGroups: Collection<String>,
    ): String? {
        if (isPrivate) return null
        fun existing(gid: String?): String? = gid?.takeIf { it in existingGroups }
        val explicit = existing(explicitGroupId)
        if (explicit != null) return explicit
        // A nested tab follows its parent's group, and stays ungrouped when the parent is
        // ungrouped. A stale explicit group on a nested tab still inherits the parent.
        if (hasParent) return existing(parentGroupId)
        // No explicit group and no parent: the tab is ungrouped (TAB_GROUP_ID_NONE).
        return null
    }
}