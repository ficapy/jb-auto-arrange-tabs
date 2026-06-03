package io.github.autoarrangetabs

import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project

/**
 * project-level editor listener。
 *
 * Listener 自身保持无状态，只把活动编辑器变化转交给项目运行时 Module。
 */
class AutoArrangeTabsFileEditorListener(private val project: Project) : FileEditorManagerListener {
    /**
     * JetBrains 在当前 editor split 的选择发生变化时触发。
     *
     * `newFile == null` 代表没有新的活动文件，不需要重新安排标签整理。
     */
    override fun selectionChanged(event: FileEditorManagerEvent) {
        if (event.newFile == null) {
            return
        }

        project.service<AutoArrangeTabsProjectService>().schedule()
    }
}
