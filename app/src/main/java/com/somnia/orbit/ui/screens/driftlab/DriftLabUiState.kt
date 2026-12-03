package com.somnia.orbit.ui.screens.driftlab

/**
 * Available interactive relaxation mini-experiences inside the Drift Lab tab.
 */
enum class DriftToyTab(
    val title: String,
    val subtitle: String
) {
    WORRY_LANTERN("烦恼星灯", "写下睡前牵挂，放飞并化作银河星尘"),
    RIPPLE_POND("星池涟漪", "轻触或划过夜湖，奏响五声音阶水滴"),
    STAR_SHEEP("跃迁星羊", "点击或开启自动巡航，伴随星羊跃过弯月")
}

/**
 * Immutable UI state backing the Drift Lab interactive mini-toys.
 */
data class DriftLabUiState(
    val activeTab: DriftToyTab = DriftToyTab.WORRY_LANTERN,
    val worryDraft: String = "",
    val worriesDissolvedTotal: Int = 0,
    val lastReleasedWorryText: String? = null,
    val isPondAutoRainEnabled: Boolean = true,
    val sheepCountedTotal: Int = 0,
    val sessionSheepCount: Int = 0,
    val isSheepAutoCruise: Boolean = false,
    val isSheepAutoDimEnabled: Boolean = true
)
