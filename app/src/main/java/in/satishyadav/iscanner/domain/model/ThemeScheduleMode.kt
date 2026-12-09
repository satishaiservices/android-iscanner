package `in`.satishyadav.iscanner.domain.model

/**
 * Controls whether the paired Day/Night palette switches automatically at 06:00 / 18:00
 * or stays pinned to Day or Night.
 */
enum class ThemeScheduleMode(
    val storageKey: String,
    val displayName: String
) {
    AUTO(storageKey = "auto", displayName = "Auto (06:00 / 18:00)"),
    DAY(storageKey = "day", displayName = "Day"),
    NIGHT(storageKey = "night", displayName = "Night");

    companion object {
        fun fromStorageKey(key: String?): ThemeScheduleMode =
            entries.firstOrNull { it.storageKey == key } ?: AUTO
    }
}
