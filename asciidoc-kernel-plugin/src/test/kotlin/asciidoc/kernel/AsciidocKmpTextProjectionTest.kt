package asciidoc.kernel

import asciidoc.kernel.engine.AsciidocKmpEngine
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The asciidoc-kmp adapter projects inline text to the **author text**: the characters
 * the author wrote in the source, before any typographic replacement or attribute
 * resolution. The parser's own source map (`ParseResult.sourceText`) provides it, so
 * titles, nested spans and paragraphs share one projection.
 */
class AsciidocKmpTextProjectionTest {
    private fun read(text: String): AsciiDocResult =
        AsciidocKmpEngine().read(
            AsciiDocSource(text = text, path = "deck.adoc"),
            AsciiDocReadOptions(),
        )

    private fun sectionTitle(result: AsciiDocResult): String =
        result.document.blocks
            .filterIsInstance<AsciiDocSection>()
            .single()
            .title
            .plainText()

    @Test
    fun `a title keeps the author apostrophe across an inline span`() {
        assertEquals("L'atelier AsciiDoc", sectionTitle(read("== L'atelier *AsciiDoc*\n")))
    }

    @Test
    fun `a literal typographic character is preserved, not mapped to ASCII`() {
        assertEquals("Le pattern \u201CQQOQCP\u201D", sectionTitle(read("== Le pattern \u201CQQOQCP\u201D\n")))
    }

    @Test
    fun `a paragraph keeps the author characters`() {
        val paragraph =
            read("Un concepteur d'application chevronn\u00e9.\n")
                .document.blocks
                .filterIsInstance<AsciiDocParagraph>()
                .single()
        assertEquals("Un concepteur d'application chevronn\u00e9.", paragraph.inlines.plainText())
    }

    @Test
    fun `a dash sequence keeps the author characters`() {
        val paragraph =
            read("Un mot -- un autre.\n")
                .document.blocks
                .filterIsInstance<AsciiDocParagraph>()
                .single()
        val text = paragraph.inlines.plainText()
        assertTrue(text.contains("--"), text)
        assertFalse(text.contains('\u2014'), text)
    }

    @Test
    fun `a typographic replacement node keeps the author characters`() {
        val paragraph =
            read("L'atelier -- (C) (R) (TM) -> ...\n")
                .document.blocks
                .filterIsInstance<AsciiDocParagraph>()
                .single()
        val text = paragraph.inlines.plainText()
        assertTrue(text.contains("L'atelier"), text)
        assertTrue(text.contains("--"), text)
        assertTrue(text.contains("(C)"), text)
        assertTrue(text.contains("->"), text)
        assertTrue(text.contains("..."), text)
        assertFalse(text.contains('\u2019'), text)
        assertFalse(text.contains('\u2014'), text)
        assertFalse(text.contains('\u2192'), text)
        assertFalse(text.contains('\u2026'), text)
    }
}
