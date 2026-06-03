package io.github.autoarrangetabs

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.panel

/**
 * Settings | Tools | Auto Arrange Tabs 配置页。
 *
 * UI 直接绑定到 [AutoArrangeTabsSettings]，输入范围和持久化层的 clamp 范围保持一致。
 */
class AutoArrangeTabsConfigurable : BoundConfigurable("Auto Arrange Tabs") {
    override fun createPanel(): DialogPanel {
        val settings = AutoArrangeTabsSettings.getInstance()

        return panel {
            row("Delay (ms):") {
                intTextField(AutoArrangeTabsSettings.MIN_MILLIS..AutoArrangeTabsSettings.MAX_MILLIS)
                    .bindIntText(settings::millis)
            }
            row("Fixed tabs:") {
                intTextField(AutoArrangeTabsSettings.MIN_FIX_TABS..AutoArrangeTabsSettings.MAX_FIX_TABS)
                    .bindIntText(settings::fixTabs)
            }
        }
    }
}
