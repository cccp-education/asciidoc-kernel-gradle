package asciidoc.kernel.revealjs

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RevealJsConverterTest {
    private fun resource(path: String): String {
        val url =
            RevealJsConverter::class.java.classLoader
                .getResource("${RevealJsConverter.RESOURCE_ROOT}/$path")
        return requireNotNull(url) { "missing resource $path" }.readText()
    }

    @Test
    fun `the index lists the entry point the gemspec and a template`() {
        val entries = RevealJsConverter.entries()

        assertTrue(entries.contains("gems/asciidoctor-revealjs-5.2.0/lib/asciidoctor-revealjs.rb"))
        assertTrue(entries.contains("specifications/asciidoctor-revealjs-5.2.0.gemspec"))
        assertTrue(entries.contains("gems/asciidoctor-revealjs-5.2.0/templates/document.html.slim"))
    }

    @Test
    fun `the gemspec pins the version and has no runtime dependency`() {
        val gemspec = resource("specifications/asciidoctor-revealjs-5.2.0.gemspec")

        assertTrue(gemspec.contains("s.version = '${RevealJsConverter.VERSION}'"))
        assertTrue(!gemspec.contains("add_runtime_dependency"))
    }

    @Test
    fun `materializeGemHome writes the gem home layout`() {
        val gemHome = Files.createTempDirectory("revealjs-gem-home").toFile()

        RevealJsConverter.materializeGemHome(gemHome)

        assertTrue(gemHome.resolve("specifications/asciidoctor-revealjs-5.2.0.gemspec").isFile)
        assertTrue(gemHome.resolve("gems/asciidoctor-revealjs-5.2.0/lib/asciidoctor-revealjs.rb").isFile)
        assertTrue(gemHome.resolve("gems/asciidoctor-revealjs-5.2.0/templates/document.html.slim").isFile)
        assertTrue(gemHome.resolve("gems/asciidoctor-revealjs-5.2.0/templates/helpers.rb").isFile)
    }

    @Test
    fun `materializeGemHome leaves no temporary file behind`() {
        val gemHome = Files.createTempDirectory("revealjs-gem-home-tmp").toFile()

        RevealJsConverter.materializeGemHome(gemHome)

        val temporaries =
            gemHome
                .walkTopDown()
                .filter { it.isFile && it.name.endsWith(".tmp") }
                .toList()
        assertTrue(temporaries.isEmpty(), "leftover temporaries: $temporaries")
    }

    @Test
    fun `cachedGemHome materializes once and reuses the cache`() {
        val gemHome = RevealJsConverter.cachedGemHome()

        assertTrue(gemHome.isDirectory)
        assertTrue(gemHome.resolve("specifications/asciidoctor-revealjs-5.2.0.gemspec").isFile)
        assertEquals(gemHome, RevealJsConverter.cachedGemHome())
    }
}
