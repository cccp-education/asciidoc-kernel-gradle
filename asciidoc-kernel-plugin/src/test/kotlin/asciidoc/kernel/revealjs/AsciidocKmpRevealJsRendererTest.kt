package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AsciidocKmpRevealJsRendererTest {
    private fun tempDir(): File = Files.createTempDirectory("kmp-revealjs").toFile()

    private val supportedOptions =
        RevealJsOptions(
            theme = "sky",
            transition = "fade",
            slideNumber = "c/t",
            width = 1408,
            height = 792,
            customCss = "talaria.css",
            imagesDir = "images",
            syntaxHighlighter = "",
            toc = "",
            icons = "",
            docInfo = "",
        )

    private fun request(
        outputDir: File,
        options: RevealJsOptions = supportedOptions,
        text: String = "= Deck\n\n== First\n\nHello *world*.\n\n== Second\n\nDone.",
    ): RevealJsRequest =
        RevealJsRequest(
            source = AsciiDocSource(text = text, path = "deck.adoc"),
            outputDir = outputDir,
            options = options,
        )

    @Test
    fun `renders a revealjs document with the supported options`() {
        val outputDir = tempDir()

        val result = AsciidocKmpRevealJsRenderer().render(request(outputDir))

        assertTrue(result.isRendered, "degraded: ${result.degradationReason}")
        val html = result.htmlFile.orFail().readText()
        assertTrue(html.contains("class=\"reveal\""))
        assertTrue(html.contains("class=\"slides\""))
        assertTrue(html.contains("<section"))
        assertTrue(html.contains("theme/sky.css"))
        assertTrue(html.contains("transition: 'fade'"))
        assertTrue(html.contains("slideNumber: 'c/t'"))
        assertTrue(html.contains("width: 1408"))
        assertTrue(html.contains("height: 792"))
        assertTrue(html.contains("talaria.css"))
        assertTrue(html.contains("Hello"))
        assertTrue(outputDir.resolve("reveal.js/dist/reveal.js").isFile)
    }

    @Test
    fun `declares a degradation when an unsupported option is requested`() {
        val outputDir = tempDir()

        val result =
            AsciidocKmpRevealJsRenderer()
                .render(request(outputDir, supportedOptions.copy(syntaxHighlighter = "coderay")))

        assertTrue(result.isDegraded)
        assertTrue(result.degradationReason.orEmpty().contains("syntaxHighlighting"))
        assertNotNull(result.htmlFile)
        assertTrue(result.htmlFile.orFail().isFile)
    }

    @Test
    fun `prefixes image targets with the images dir`() {
        val outputDir = tempDir()
        val text = "= Deck\n\n== Slide\n\nimage::sunset.jpg[]"

        val result = AsciidocKmpRevealJsRenderer().render(request(outputDir, text = text))

        assertTrue(result.isRendered, "degraded: ${result.degradationReason}")
        val html = result.htmlFile.orFail().readText()
        assertTrue(html.contains("src=\"images/sunset.jpg\""))
    }

    @Test
    fun `exposes the kmp engine id and its partial capabilities`() {
        val renderer = AsciidocKmpRevealJsRenderer()

        assertEquals(RevealJsEngineIds.ASCIIDOC_KMP, renderer.id)
        assertTrue(renderer.supports(RevealJsOption.THEME))
        assertTrue(renderer.supports(RevealJsOption.TRANSITION))
        assertFalse(renderer.supports(RevealJsOption.SYNTAX_HIGHLIGHTING))
        assertFalse(renderer.supports(RevealJsOption.TOC))
        assertFalse(renderer.supports(RevealJsOption.DOC_INFO))
    }

    private fun <T> T?.orFail(): T = requireNotNull(this) { "expected a value" }
}
