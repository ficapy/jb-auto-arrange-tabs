package io.github.autoarrangetabs

/**
 * 纯 Kotlin 的标签排列决策 Module。
 *
 * 这里不依赖 JetBrains 平台类型，只处理“标签身份、pinned 状态、活动标签、固定范围”
 * 这些迁移自 VS Code 扩展的领域规则。调用方拿到 [Plan] 后再决定如何把顺序应用到具体 UI。
 */
object TabArrangement {
    /**
     * 参与排列计算的标签快照。
     *
     * [id] 必须能稳定区分同名文件或同名标签；在 JetBrains Adapter 中通常使用 `TabInfo` 本身。
     */
    data class Tab<T>(
        val id: T,
        val pinned: Boolean,
    )

    /**
     * 一次可执行的标签重排计划。
     *
     * [orderedIds] 是完整的新顺序，调用方不需要再理解 fixed tabs 或 pinned tabs 的规则。
     */
    data class Plan<T>(
        val activeId: T,
        val fromIndex: Int,
        val toIndex: Int,
        val orderedIds: List<T>,
    )

    /**
     * 根据当前标签快照计算是否需要移动活动标签。
     *
     * 返回 `null` 表示本次不应移动：例如活动标签不存在、位于固定范围内、是 pinned 标签，
     * 或已经位于第一个可移动位置。返回 [Plan] 时，活动标签会被放到第一个非 pinned 位置。
     */
    fun <T> plan(tabs: List<Tab<T>>, activeId: T, fixTabs: Int): Plan<T>? {
        val activeIndex = tabs.indexOfFirst { it.id == activeId }
        if (activeIndex !in tabs.indices) {
            return null
        }
        if (activeIndex < fixTabs) {
            return null
        }
        if (tabs[activeIndex].pinned) {
            return null
        }

        val firstMovableIndex = tabs.indexOfFirst { !it.pinned }
        if (firstMovableIndex == -1 || activeIndex <= firstMovableIndex) {
            return null
        }

        val orderedIds = tabs.map { it.id }.toMutableList()
        val activeTab = orderedIds.removeAt(activeIndex)
        orderedIds.add(firstMovableIndex, activeTab)

        return Plan(
            activeId = activeId,
            fromIndex = activeIndex,
            toIndex = firstMovableIndex,
            orderedIds = orderedIds,
        )
    }
}
