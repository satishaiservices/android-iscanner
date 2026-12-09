package `in`.satishyadav.iscanner.domain.model

data class ResolvedTheme(
    val family: ThemeFamily = ThemeFamily.COFFEE,
    val mode: ThemeScheduleMode = ThemeScheduleMode.AUTO,
    val isDark: Boolean = false,
    val variantName: String = family.variantName(isDark),
    val nextTransitionLabel: String = "18:00"
)
