package io.github.autoarrangetabs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TabArrangementTest {
    @Test
    fun `active tab outside fixed range moves to first non-pinned tab`() {
        val plan = TabArrangement.plan(
            tabs = tabs(false, false, false, false, false),
            activeId = 4,
            fixTabs = 3,
        )

        assertEquals(0, plan?.toIndex)
        assertEquals(listOf(4, 0, 1, 2, 3), plan?.orderedIds)
    }

    @Test
    fun `pinned tabs stay before first movable tab`() {
        val plan = TabArrangement.plan(
            tabs = tabs(true, true, false, false, false),
            activeId = 4,
            fixTabs = 3,
        )

        assertEquals(2, plan?.toIndex)
        assertEquals(listOf(0, 1, 4, 2, 3), plan?.orderedIds)
    }

    @Test
    fun `active tab inside fixed range does not move`() {
        val plan = TabArrangement.plan(
            tabs = tabs(false, false, false, false),
            activeId = 2,
            fixTabs = 3,
        )

        assertNull(plan)
    }

    @Test
    fun `active pinned tab does not move`() {
        val plan = TabArrangement.plan(
            tabs = tabs(true, true, false, false),
            activeId = 1,
            fixTabs = 1,
        )

        assertNull(plan)
    }

    @Test
    fun `invalid active index does not move`() {
        val plan = TabArrangement.plan(
            tabs = tabs(false, false, false),
            activeId = -1,
            fixTabs = 1,
        )

        assertNull(plan)
    }

    @Test
    fun `active tab identity is preserved when building order`() {
        val active = Any()
        val first = Any()
        val middle = Any()
        val plan = TabArrangement.plan(
            tabs = listOf(
                TabArrangement.Tab(id = first, pinned = false),
                TabArrangement.Tab(id = middle, pinned = false),
                TabArrangement.Tab(id = active, pinned = false),
            ),
            activeId = active,
            fixTabs = 1,
        )

        assertEquals(active, plan?.activeId)
        assertEquals(listOf(active, first, middle), plan?.orderedIds)
    }

    private fun tabs(vararg pinnedStates: Boolean): List<TabArrangement.Tab<Int>> {
        return pinnedStates.mapIndexed { index, pinned -> TabArrangement.Tab(id = index, pinned = pinned) }
    }
}
