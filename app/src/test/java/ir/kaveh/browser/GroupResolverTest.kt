package ir.kaveh.browser

import ir.kaveh.browser.browser.GroupResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroupResolverTest {

    private val groups = listOf("g-1", "g-2")

    @Test
    fun newTabOpenedFromGroupedActiveTabStaysInSameGroup() {
        assertEquals(
            "g-1",
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = false,
                parentGroupId = null,
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun newTabOpenedFromUngroupedTabStaysUngrouped() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = false,
                parentGroupId = null,
                activeGroupId = null,
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun privateTabNeverJoinsAGroup() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = true,
                explicitGroupId = "g-1",
                hasParent = true,
                parentGroupId = "g-1",
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun explicitGroupWins() {
        assertEquals(
            "g-2",
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = "g-2",
                hasParent = true,
                parentGroupId = "g-1",
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun staleExplicitGroupFallsBackToActiveGroup() {
        assertEquals(
            "g-1",
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = "g-removed",
                hasParent = false,
                parentGroupId = null,
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun nestedTabFollowsParentGroup() {
        assertEquals(
            "g-2",
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = true,
                parentGroupId = "g-2",
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun nestedTabOfUngroupedParentStaysUngrouped() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = true,
                parentGroupId = null,
                activeGroupId = "g-1",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun removedActiveGroupIsIgnored() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = false,
                parentGroupId = null,
                activeGroupId = "g-removed",
                existingGroups = groups,
            ),
        )
    }
}
