package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import org.asciidoctor.jruby.AsciidoctorJRuby
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The reference-engine contract.
 *
 * It runs only when an AsciidoctorJ gem home containing the
 * `asciidoctor-revealjs` converter is provided through the
 * `revealjs.gem.home` system property, so the default CI stays offline. The
 * same assertions can be reused by future adapters (`asciidoc-kmp`,
 * `asciidoctor-gradle`) by swapping the renderer factory.
 */
class AsciidoctorJRevealJsRendererContractTest {
    private val gemHome: File? = System.getProperty("revealjs.gem.home")?.let(::File)

    private fun referenceRenderer(): AsciidoctorJRevealJsRenderer {
        assumeTrue(gemHome?.isDirectory == true, "revealjs.gem.home is not configured")
        return AsciidoctorJRevealJsRenderer(AsciidoctorJRuby.Factory.create(requireNotNull(gemHome).absolutePath))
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

    private fun <T> T?.orFail(): T = requireNotNull(this) { "expected a value" }
}
