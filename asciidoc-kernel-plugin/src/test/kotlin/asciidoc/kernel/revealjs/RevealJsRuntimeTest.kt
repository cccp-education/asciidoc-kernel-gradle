package asciidoc.kernel.revealjs

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RevealJsRuntimeTest {
    @Test
    fun `the version metadata matches the exposed constant`() {
        assertEquals(RevealJsRuntime.VERSION, RevealJsRuntime.recordedVersion())
    }

    @Test
    fun `the index lists the entry point runtime files`() {
        val entries = RevealJsRuntime.entries()

        assertTrue(entries.contains("reveal.js/dist/reveal.js"))
        assertTrue(entries.contains("reveal.js/dist/reveal.css"))
        assertTrue(entries.contains("reveal.js/dist/reset.css"))
        assertTrue(entries.contains("reveal.js/LICENSE"))
        assertTrue(entries.any { entry -> entry.startsWith("reveal.js/dist/theme/") && entry.endsWith(".css") })
        assertTrue(entries.any { entry -> entry.contains("/fonts/") })
        assertTrue(entries.contains("reveal.js/plugin/notes/notes.js"))
        assertTrue(entries.contains("reveal.js/plugin/zoom/zoom.js"))
        assertTrue(entries.contains("reveal.js/plugin/search/search.js"))
    }

    @Test
    fun `every indexed entry exists as a resource`() {
        val entries = RevealJsRuntime.entries()

        assertTrue(entries.isNotEmpty())
        entries.forEach { entry ->
            assertNotNull(
                RevealJsRuntime::class.java.classLoader.getResource("${RevealJsRuntime.RESOURCE_ROOT}/$entry"),
                "missing resource $entry",
            )
        }
    }

    @Test
    fun `copyTo writes every entry with content`() {
        val outputDir = Files.createTempDirectory("revealjs-runtime").toFile()

        val files = RevealJsRuntime.copyTo(outputDir)

        assertEquals(RevealJsRuntime.entries().size, files.size)
        files.forEach { file ->
            assertTrue(file.isFile, "missing ${file.path}")
            assertTrue(file.length() > 0, "empty ${file.path}")
        }
        assertTrue(outputDir.resolve("reveal.js/dist/reveal.js").length() > 0)
        assertTrue(outputDir.resolve("reveal.js/dist/theme/fonts").isDirectory)
    }

    @Test
    fun `copyTo is idempotent`() {
        val outputDir = Files.createTempDirectory("revealjs-runtime").toFile()

        val first = RevealJsRuntime.copyTo(outputDir)
        val second = RevealJsRuntime.copyTo(outputDir)

        assertEquals(first.map { it.name }.sorted(), second.map { it.name }.sorted())
        assertTrue(outputDir.resolve("reveal.js/dist/reveal.js").isFile)
    }
}
