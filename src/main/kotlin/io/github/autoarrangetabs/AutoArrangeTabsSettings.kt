package io.github.autoarrangetabs

import com.intellij.openapi.components.RoamingType
import com.intellij.openapi.components.SerializablePersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service

/**
 * 应用级持久化设置。
 *
 * 插件默认所有项目共享同一份设置；写入时会把数值限制在 VS Code 原扩展声明的范围内。
 */
@Service(Service.Level.APP)
@State(
    name = "AutoArrangeTabsSettings",
    storages = [Storage(value = "autoArrangeTabs.xml", roamingType = RoamingType.DISABLED)],
)
class AutoArrangeTabsSettings : SerializablePersistentStateComponent<AutoArrangeTabsSettings.State>(State()) {
    /**
     * 活动标签切换后等待多久再整理，单位毫秒。
     */
    var millis: Int
        get() = state.millis
        set(value) {
            updateState { it.copy(millis = value.coerceIn(MIN_MILLIS, MAX_MILLIS)) }
        }

    /**
     * 活动标签位于左侧前 N 个位置时不移动。
     */
    var fixTabs: Int
        get() = state.fixTabs
        set(value) {
            updateState { it.copy(fixTabs = value.coerceIn(MIN_FIX_TABS, MAX_FIX_TABS)) }
        }

    /**
     * 不可变状态快照，供 [SerializablePersistentStateComponent] 做 copy-on-write 持久化。
     */
    data class State(
        @JvmField val millis: Int = DEFAULT_MILLIS,
        @JvmField val fixTabs: Int = DEFAULT_FIX_TABS,
    )

    companion object {
        const val DEFAULT_MILLIS: Int = 3000
        const val MIN_MILLIS: Int = 0
        const val MAX_MILLIS: Int = 100000

        const val DEFAULT_FIX_TABS: Int = 3
        const val MIN_FIX_TABS: Int = 1
        const val MAX_FIX_TABS: Int = 9

        fun getInstance(): AutoArrangeTabsSettings = service()
    }
}
