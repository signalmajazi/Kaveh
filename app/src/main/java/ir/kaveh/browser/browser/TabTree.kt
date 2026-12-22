package ir.kaveh.browser.browser

/**
 * Pure ordering helper for nested tabs: root tabs keep their original order and every child tab
 * is emitted right after its parent with an increased depth. Cycles and orphan parents are
 * treated as roots so the UI always renders each tab exactly once.
 */
object TabTree {

    fun <T> order(
        tabs: List<T>,
        idOf: (T) -> String,
        parentOf: (T) -> String?,
    ): List<Pair<T, Int>> {
        if (tabs.isEmpty()) return emptyList()
        val byId = tabs.associateBy(idOf)
        val result = ArrayList<Pair<T, Int>>(tabs.size)
        val placed = HashSet<String>()

        fun hasValidParent(tab: T): Boolean {
            val parent = parentOf(tab) ?: return false
            return parent != idOf(tab) && byId.containsKey(parent)
        }

        fun place(tab: T, depth: Int) {
            val id = idOf(tab)
            if (!placed.add(id)) return
            result.add(tab to depth)
            tabs.forEach { candidate ->
                if (parentOf(candidate) == id && idOf(candidate) != id) {
                    place(candidate, depth + 1)
                }
            }
        }

        tabs.filter { !hasValidParent(it) }.forEach { place(it, 0) }
        // Tabs that are part of a parent cycle are still rendered, as roots.
        tabs.filter { idOf(it) !in placed }.forEach { place(it, 0) }
        return result
    }
}
