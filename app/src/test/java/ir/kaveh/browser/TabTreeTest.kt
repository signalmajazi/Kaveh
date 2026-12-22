package ir.kaveh.browser

import ir.kaveh.browser.browser.TabTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabTreeTest {

    private data class T(val id: String, val parent: String?)

    private fun order(tabs: List<T>): List<Pair<String, Int>> =
        TabTree.order(tabs, { it.id }, { it.parent }).map { it.first.id to it.second }

    @Test
    fun emptyListReturnsEmpty() {
        assertTrue(TabTree.order(emptyList<T>(), { it.id }, { it.parent }).isEmpty())
    }

    @Test
    fun keepsRootOrderAndNestsChildrenRightAfterParent() {
        val tabs = listOf(
            T("a", null),
            T("b", null),
            T("c", null),
        )
        assertEquals(
            listOf("a" to 0, "b" to 0, "c" to 0),
            order(tabs),
        )

        val nested = listOf(
            T("a", null),
            T("b", null),
            T("b1", "b"),
            T("b1x", "b1"),
            T("b2", "b"),
            T("c", null),
        )
        assertEquals(
            listOf("a" to 0, "b" to 0, "b1" to 1, "b1x" to 2, "b2" to 1, "c" to 0),
            order(nested),
        )
    }

    @Test
    fun orphanParentIsTreatedAsRoot() {
        val tabs = listOf(
            T("a", null),
            T("x", "missing"),
            T("a1", "a"),
        )
        assertEquals(
            listOf("a" to 0, "a1" to 1, "x" to 0),
            order(tabs),
        )
    }

    @Test
    fun selfParentIsTreatedAsRoot() {
        val tabs = listOf(T("a", "a"), T("b", null))
        assertEquals(listOf("a" to 0, "b" to 0), order(tabs))
    }

    @Test
    fun cycleStillRendersEveryTabExactlyOnce() {
        val tabs = listOf(
            T("root", null),
            T("a", "b"),
            T("b", "a"),
            T("c", "b"),
        )
        val result = order(tabs)
        assertEquals(tabs.size, result.size)
        assertEquals(tabs.map { it.id }.toSet(), result.map { it.first }.toSet())
        assertEquals("root" to 0, result.first())
    }
}
