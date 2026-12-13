package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class RevealJsRequestTest {
    private val outputDir = File("/tmp/revealjs")

    @Test
    fun `defaults cover the neutral source options and language`() {
        val request = RevealJsRequest(source = AsciiDocSource(text = "= Deck"), outputDir = outputDir)

        assertEquals(RevealJsOptions(), request.options)
        assertEquals("en", request.language)
        assertNull(request.assetsDir)
    }

    @Test
    fun `attributes combine catalog options and source attributes`() {
        val request =
            RevealJsRequest(
                source =
                    AsciiDocSource(
                        text = "= Deck",
                        attributes = mapOf("build-gradle" to "/tmp/build.gradle.kts"),
                    ),
                outputDir = outputDir,
                options = RevealJsOptions(customCss = "talaria.css"),
            )

        assertEquals("talaria.css", request.attributes()["revealjs_customcss"])
        assertEquals("/tmp/build.gradle.kts", request.attributes()["build-gradle"])
        assertEquals("sky", request.attributes()["revealjs_theme"])
    }

    @Test
    fun `explicit options win over source attributes`() {
        val request =
            RevealJsRequest(
                source =
                    AsciiDocSource(
                        text = "= Deck",
                        attributes = mapOf("revealjs_theme" to "black"),
                    ),
                outputDir = outputDir,
                options = RevealJsOptions(theme = "sky"),
            )

        assertEquals("sky", request.attributes()["revealjs_theme"])
    }

    @Test
    fun `rejects a blank output dir path`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsRequest(source = AsciiDocSource(text = "= Deck"), outputDir = File(""))
        }
    }

    @Test
    fun `rejects a blank language`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsRequest(
                source = AsciiDocSource(text = "= Deck"),
                outputDir = outputDir,
                language = "   ",
            )
        }
    }

    @Test
    fun `rejects a blank assets dir path`() {
        assertFailsWith<IllegalArgumentException> {
            RevealJsRequest(
                source = AsciiDocSource(text = "= Deck"),
                outputDir = outputDir,
                assetsDir = File(""),
            )
        }
    }
}
