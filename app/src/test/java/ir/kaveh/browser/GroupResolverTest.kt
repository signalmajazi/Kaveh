package ir.kaveh.browser

import ir.kaveh.browser.browser.GroupResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroupResolverTest {

    private val groups = listOf("g-1", "g-2")

    @Test
    fun newTabWithGroupedTabActiveStaysUngrouped() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = null,
                hasParent = false,
                parentGroupId = null,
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
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun staleExplicitGroupFallsBackToParentGroup() {
        assertEquals(
            "g-2",
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = "g-removed",
                hasParent = true,
                parentGroupId = "g-2",
                existingGroups = groups,
            ),
        )
    }

    @Test
    fun staleExplicitGroupWithoutParentStaysUngrouped() {
        assertNull(
            GroupResolver.resolve(
                isPrivate = false,
                explicitGroupId = "g-removed",
                hasParent = false,
                parentGroupId = null,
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
                existingGroups = groups,
            ),
        )
    }
}