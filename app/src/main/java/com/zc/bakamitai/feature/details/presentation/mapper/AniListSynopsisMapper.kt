package com.zc.bakamitai.feature.details.presentation.mapper

private val LINE_BREAK = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val TAG = Regex("""<[^>]+>""")
private val SPACES_AROUND_NEWLINE = Regex("""[ \t]*\n[ \t]*""")
private val EXTRA_BLANK_LINES = Regex("""\n{3,}""")
private val ENTITIES = mapOf(
    "&amp;" to "&",
    "&lt;" to "<",
    "&gt;" to ">",
    "&quot;" to "\"",
    "&#039;" to "'",
    "&#39;" to "'",
    "&apos;" to "'",
    "&nbsp;" to " ",
    "&mdash;" to "—",
    "&ndash;" to "–",
    "&hellip;" to "…",
)

/**
 * AniList's description as plain text (docs/anilist-api.md §4): `<br>` becomes a line break (AniList often sends
 * `<br>` and a real line break together), every other tag is dropped, the common entities are decoded, and blank
 * lines are kept to one between paragraphs. `null` when nothing is left.
 */
fun String.toPlainSynopsis(): String? {
    var text = replace("\r\n", "\n").replace(LINE_BREAK, "\n").replace(TAG, "")
    ENTITIES.forEach { (entity, character) -> text = text.replace(entity, character) }
    return text
        .replace(SPACES_AROUND_NEWLINE, "\n")
        .replace(EXTRA_BLANK_LINES, "\n\n")
        .trim()
        .ifBlank { null }
}
