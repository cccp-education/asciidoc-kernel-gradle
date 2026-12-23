package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import org.asciidoctor.jruby.AsciidoctorJRuby
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The reference-engine contract.
 *
 * It renders with the vendored `asciidoctor-revealjs` converter by default, so
 * the real engine is exercised in CI without a Ruby tool chain. An external gem
 * home can still be supplied through `revealjs.gem.home` to validate another
 * converter build. The same assertions can be reused by future adapters
 * (`asciidoc-kmp`, `asciidoctor-gradle`) by swapping the renderer factory.
 */
class AsciidoctorJRevealJsRendererContractTest {
    private fun referenceRenderer(): AsciidoctorJRevealJsRenderer {
        val gemHome = System.getProperty("revealjs.gem.home")?.let(::File)
        return if (gemHome != null) {
            AsciidoctorJRevealJsRenderer(AsciidoctorJRuby.Factory.create(gemHome.absolutePath))
        } else {
            AsciidoctorJRevealJsRenderer.withBundledConverter()
        }
    }

    private fun deck(outputDir: File): RevealJsRequest =
        RevealJsRequest(
            source =
                AsciiDocSource(
                    text =
                        """
                        = Deck

                        == First

                        Hello

                        == Second

                        World
                        """.trimIndent(),
                ),
            outputDir = outputDir,
            options =
                RevealJsOptions(
                    theme = "sky",
                    transition = "fade",
                    slideNumber = "c/t",
                    width = 1408,
                    height = 792,
                    customCss = "talaria.css",
                ),
        )

    @Test
    fun `renders a structural revealjs document`() {
        val result = referenceRenderer().render(deck(Files.createTempDirectory("revealjs-contract").toFile()))

        assertTrue(result.isRendered, "degraded: ${result.degradationReason}")
        val html = result.htmlFile.orFail().readText()
        assertTrue(html.contains("class=\"reveal\""), "missing the reveal container")
        assertTrue(html.contains("class=\"slides\""), "missing the slides container")
        assertTrue(html.contains("<section"), "missing the rendered slides")
    }

    @Test
    fun `applies the option matrix to the output`() {
        val result = referenceRenderer().render(deck(Files.createTempDirectory("revealjs-contract").toFile()))

        assertTrue(result.isRendered, "degraded: ${result.degradationReason}")
        val html = result.htmlFile.orFail().readText()
        assertTrue(html.contains("theme/sky.css"), "the theme must be linked")
        assertTrue(Regex("""transition:\s*'fade'""").containsMatchIn(html), "transition not applied")
        assertTrue(Regex("""slideNumber:\s*'c/t'""").containsMatchIn(html), "slide number not applied")
        assertTrue(Regex("""width:\s*1408""").containsMatchIn(html), "width not applied")
        assertTrue(Regex("""height:\s*792""").containsMatchIn(html), "height not applied")
        assertTrue(html.contains("talaria.css"), "the additional stylesheet must be linked")
    }

    @Test
    fun `every reveal js asset referenced by the generated html is copied`() {
        val outputDir = Files.createTempDirectory("revealjs-contract-plugins").toFile()

        val result = referenceRenderer().render(deck(outputDir))

        assertTrue(result.isRendered, "degraded: ${result.degradationReason}")
        val html = result.htmlFile.orFail().readText()
        val references =
            Regex("""reveal\.js/[A-Za-z0-9._/-]+\.[A-Za-z0-9]+""")
                .findAll(html)
                .map { match -> match.value }
                .distinct()
                .toList()
        assertTrue(references.contains("reveal.js/plugin/notes/notes.js"), "speaker notes plugin must be referenced")
        assertTrue(references.contains("reveal.js/plugin/zoom/zoom.js"), "zoom plugin must be referenced")
        val missing = references.filterNot { reference -> outputDir.resolve(reference).isFile }
        assertTrue(missing.isEmpty(), "dangling reveal.js asset references: $missing")
    }

    private fun <T> T?.orFail(): T = requireNotNull(this) { "expected a value" }
}
