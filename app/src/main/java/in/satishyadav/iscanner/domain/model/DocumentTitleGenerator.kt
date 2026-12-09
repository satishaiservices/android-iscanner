package `in`.satishyadav.iscanner.domain.model

/**
 * Generates auto-incremented default document titles ("Document01", "Document02", ...).
 */
object DocumentTitleGenerator {

    private val pattern = Regex("""^Document(\d+)$""")

    fun nextTitle(existingTitles: Collection<String>): String {
        val maxNumber = existingTitles
            .mapNotNull { title -> pattern.matchEntire(title.trim())?.groupValues?.get(1)?.toIntOrNull() }
            .maxOrNull() ?: 0
        val next = maxNumber + 1
        return if (next < 10) "Document0$next" else "Document$next"
    }
}
