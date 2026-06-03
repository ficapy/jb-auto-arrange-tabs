package io.github.autoarrangetabs

import com.intellij.openapi.application.EDT
import com.intellij.openapi.components.Service
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.project.Project
import com.intellij.ui.tabs.JBTabsEx
import com.intellij.ui.tabs.TabInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * 项目级运行时 Module。
 *
 * 对外 Interface 只有 [schedule]：每次活动编辑器变化时重新安排一次延迟整理。
 * JetBrains 平台相关的读取与写入都留在这里，核心排列规则委托给 [TabArrangement]。
 */
@Service(Service.Level.PROJECT)
class AutoArrangeTabsProjectService(
    private val project: Project,
    private val coroutineScope: CoroutineScope,
) {
    private var arrangeJob: Job? = null

    /**
     * 取消上一轮尚未执行的整理任务，并按当前配置重新延迟执行。
     *
     * `millis = 0` 时仍走 coroutine 调度，语义是“尽快在 EDT 上执行”，而不是同步阻塞 listener。
     */
    fun schedule() {
        arrangeJob?.cancel()

        val delayMillis = AutoArrangeTabsSettings.getInstance().millis.toLong()
        val job = coroutineScope.launch(start = CoroutineStart.LAZY) {
            try {
                delay(delayMillis)
                withContext(Dispatchers.EDT) {
                    arrangeSelectedTab()
                }
            } finally {
                if (arrangeJob === coroutineContext[Job]) {
                    arrangeJob = null
                }
            }
        }
        arrangeJob = job
        job.start()
    }

    /**
     * 读取当前 editor split 的可见标签，并把纯排列计划应用回 JetBrains tab UI。
     *
     * 必须在 EDT 上执行，因为 `currentWindow`、`tabbedPane` 和 `sortTabs` 都是 Swing/UI 状态。
     */
    private fun arrangeSelectedTab() {
        if (project.isDisposed) {
            return
        }

        val window = FileEditorManagerEx.getInstanceExIfCreated(project)?.currentWindow ?: return
        if (window.isDisposed) {
            return
        }

        val tabs = window.tabbedPane.tabs as? JBTabsEx ?: return
        val selectedTab = tabs.selectedInfo ?: return
        val currentTabs = tabs.tabs
        val plan = TabArrangement.plan(
            tabs = currentTabs.map { TabArrangement.Tab(id = it, pinned = it.isPinned) },
            activeId = selectedTab,
            fixTabs = AutoArrangeTabsSettings.getInstance().fixTabs,
        ) ?: return

        applyPlan(tabs, plan)
    }

    /**
     * 用 `JBTabsEx.sortTabs` 应用完整顺序。
     *
     * JetBrains 没有公开的 editor-manager 层 move 接口；`sortTabs` 是这里最小的 UI Adapter。
     */
    private fun applyPlan(tabs: JBTabsEx, plan: TabArrangement.Plan<TabInfo>) {
        val order = plan.orderedIds.withIndex().associate { it.value to it.index }
        tabs.sortTabs { left, right ->
            val leftIndex = order[left] ?: Int.MAX_VALUE
            val rightIndex = order[right] ?: Int.MAX_VALUE
            leftIndex.compareTo(rightIndex)
        }
    }
}
