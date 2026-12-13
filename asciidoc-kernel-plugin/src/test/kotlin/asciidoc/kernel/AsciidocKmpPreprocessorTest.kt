package asciidoc.kernel

import asciidoc.kernel.engine.AsciidocKmpEngine
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What the asciidoc-kmp reader gets from the parser's preprocessor
 * (asciidoc-parser 0.2.0): include attributes, conditionals, attributes from
 * the caller, and locations and diagnostics that name the right file.
 */
class AsciidocKmpPreprocessorTest {
    private val files =
        mapOf(
            "scenes/part.adoc" to "== Part\n\nPart text.\n\ninclude::detail.adoc[]\n",
            "scenes/detail.adoc" to "Detail text.\n",
            "snippets/code.txt" to "skipped\n// tag::keep[]\nkept\n// end::keep[]\nskipped\n",
        )

    private fun read(
        text: String,
        attributes: Map<String, String> = emptyMap(),
    ): AsciiDocResult =
        AsciidocKmpEngine().read(
            AsciiDocSource(text = text, path = "deck.adoc", attributes = attributes),
            AsciiDocReadOptions(includeResolver = { path -> files[path] }),
        )

    private fun sections(blocks: List<AsciiDocBlock>): List<AsciiDocSection> = blocks.filterIsInstance<AsciiDocSection>()

    @Test
    fun `leveloffset nests the included section and nested includes resolve from the including file`() {
        val result = read("== Main\n\ninclude::scenes/part.adoc[leveloffset=+1]\n\n== Next\n")

        val top = sections(result.document.blocks)
        assertEquals(listOf("Main", "Next"), top.map { it.title.plainText().trim() })
        val part = sections(top.first().blocks).single()
        assertEquals(2, part.level)
        assertEquals("Part", part.title.plainText().trim())
        assertEquals(
            listOf("Part text.", "Detail text."),
            part.blocks.filterIsInstance<AsciiDocParagraph>().map { it.inlines.plainText().trim() },
        )
        assertTrue(result.diagnostics.isEmpty(), result.diagnostics.toString())
    }

    @Test
    fun `a tag selects the lines of an include inside a listing`() {
        val result = read("----\ninclude::snippets/code.txt[tag=keep]\n----\n")

        val listing =
            result.document.blocks
                .filterIsInstance<AsciiDocListing>()
                .single()
        assertEquals("kept", listing.text.trim())
    }

    @Test
    fun `conditionals follow the attributes of the caller`() {
        val text = "ifdef::draft[]\nDraft only.\nendif::[]\n\nifndef::draft[]\nFinal only.\nendif::[]\n"

        fun paragraphs(attributes: Map<String, String>): List<String> =
            read(text, attributes)
                .document.blocks
                .filterIsInstance<AsciiDocParagraph>()
                .map { it.inlines.plainText().trim() }

        assertEquals(listOf("Final only."), paragraphs(emptyMap()))
        assertEquals(listOf("Draft only."), paragraphs(mapOf("draft" to "")))
    }

    @Test
    fun `locations and diagnostics name the file a line comes from`() {
        val result = read("Intro.\n\ninclude::scenes/part.adoc[]\n\ninclude::scenes/missing.adoc[]\n")

        val part = sections(result.document.blocks).single()
        assertEquals(SourceLocation("scenes/part.adoc", 1), part.location)
        val detail = part.blocks.filterIsInstance<AsciiDocParagraph>().last()
        assertEquals(SourceLocation("scenes/detail.adoc", 1), detail.location)

        val missing = result.diagnostics.single()
        assertEquals(AsciiDocDiagnosticSeverity.ERROR, missing.severity)
        assertEquals(SourceLocation("deck.adoc", 5), missing.location)
    }

    @Test
    fun `file includes and conditionals leave no include or conditional node`() {
        val result = read("Intro.\n\ninclude::scenes/part.adoc[]\n\nifdef::draft[]\nDraft.\nendif::[]\n\nFinal.\n")

        val unknown =
            allBlocks(result.document.blocks)
                .mapNotNull { (it as? AsciiDocUnknownBlock)?.name }

        assertTrue(
            unknown.none { it == "include-url" || it.lowercase().contains("conditional") },
            unknown.toString(),
        )
    }

    @Test
    fun `a url include stays as an include-url block with a warning`() {
        val result = read("include::https://example.com/part.adoc[]\n")

        val unknown =
            allBlocks(result.document.blocks)
                .mapNotNull { (it as? AsciiDocUnknownBlock)?.name }
        assertTrue(unknown.any { it == "include-url" }, unknown.toString())

        val warning = result.diagnostics.single()
        assertEquals(AsciiDocDiagnosticSeverity.WARNING, warning.severity)
    }

    private fun allBlocks(blocks: List<AsciiDocBlock>): List<AsciiDocBlock> =
        blocks.flatMap { block ->
            listOf(block) +
                when (block) {
                    is AsciiDocSection -> allBlocks(block.blocks)
                    is AsciiDocContainer -> allBlocks(block.blocks)
                    is AsciiDocAdmonition -> allBlocks(block.blocks)
                    is AsciiDocDescriptionList -> block.items.flatMap { allBlocks(it.blocks) }
                    else -> emptyList()
                }
        }
}
