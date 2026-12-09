package `in`.satishyadav.iscanner.domain.model

/**
 * Five curated Day/Night paired color families for iScanner.
 */
enum class ThemeFamily(
    val storageKey: String,
    val displayName: String,
    val dayVariantName: String,
    val nightVariantName: String
) {
    COFFEE(
        storageKey = "coffee",
        displayName = "Coffee",
        dayVariantName = "Latte",
        nightVariantName = "Espresso"
    ),
    AQUATIC_BLUE(
        storageKey = "aquatic_blue",
        displayName = "Aquatic Blue",
        dayVariantName = "Mist",
        nightVariantName = "Abyss"
    ),
    LAVENDER(
        storageKey = "lavender",
        displayName = "Lavender",
        dayVariantName = "Lilac",
        nightVariantName = "Velvet"
    ),
    EMERALD_SAGE(
        storageKey = "emerald_sage",
        displayName = "Emerald Sage",
        dayVariantName = "Mint",
        nightVariantName = "Forest"
    ),
    CRIMSON_SLATE(
        storageKey = "crimson_slate",
        displayName = "Crimson Slate",
        dayVariantName = "Alabaster",
        nightVariantName = "Obsidian"
    );

    fun variantName(isDark: Boolean): String = if (isDark) nightVariantName else dayVariantName

    companion object {
        fun fromStorageKey(key: String?): ThemeFamily =
            entries.firstOrNull { it.storageKey == key } ?: COFFEE
    }
}
