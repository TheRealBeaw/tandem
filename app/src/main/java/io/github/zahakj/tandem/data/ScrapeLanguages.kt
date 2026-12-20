package io.github.zahakj.tandem.data

/** Which language a scraped text or picture comes in, from the user's choice down to English. */
object ScrapeLanguages {
    const val FALLBACK = "en"

    /**
     * The languages to try, best first: the one the user picked, else the app's (when [LANGUAGES] has its language),
     * then English. A tag with a country ("pt-BR") is followed by its bare language ("pt"), for the sources that don't
     * tell the two apart. Each appears once, so an English pick never asks for English twice.
     */
    fun chain(chosen: String, app: String): List<String> =
        listOfNotNull(chosen.takeIf { it.isNotBlank() }, app.takeIf { bare(it) in LANGUAGES }, FALLBACK)
            .flatMap { listOf(it, bare(it)) }.distinct()

    /** The text of the first language in [langs] that has one. A language outside the chain is never used. */
    fun <T> pick(items: List<T>, langs: List<String>, langOf: (T) -> String, textOf: (T) -> String?): String? =
        langs.firstNotNullOfOrNull { l -> items.firstOrNull { langOf(it) == l }?.let(textOf)?.trim()?.takeIf(String::isNotEmpty) }

    /**
     * How well the [languages] a picture is in fit [chain], by the place of the best of them: 0 when it names none
     * (what says nothing about its language is taken as fitting), and the chain's length when none is in the chain, so
     * it comes after every language that is.
     */
    fun rankOf(languages: Collection<String>, chain: List<String>): Int {
        if (languages.isEmpty()) return 0
        val places = chain.map { it.lowercase() }
        return languages.minOf { language -> places.indexOf(language.lowercase()).let { if (it < 0) places.size else it } }
    }

    private fun bare(tag: String) = tag.substringBefore('-')
}
