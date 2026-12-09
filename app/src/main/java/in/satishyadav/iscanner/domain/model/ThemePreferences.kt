package `in`.satishyadav.iscanner.domain.model

data class ThemePreferences(
    val family: ThemeFamily = ThemeFamily.COFFEE,
    val mode: ThemeScheduleMode = ThemeScheduleMode.AUTO
)
