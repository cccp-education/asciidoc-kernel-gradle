package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import org.asciidoctor.Asciidoctor
import org.asciidoctor.Options
import org.asciidoctor.SafeMode
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Suppress("DEPRECATION", "UNCHECKED_CAST")
class AsciidoctorJRevealJsRendererTest {
    private class RecordingAsciidoctor(
        private val html: String = "<html><body><div class=\"reveal\"></div></body></html>",
        private val failure: RuntimeException? = null,
    ) : InvocationHandler {
        var options: Options? = null

        val engine: Asciidoctor =
            Proxy.newProxyInstance(
                Asciidoctor::class.java.classLoader,
                arrayOf(Asciidoctor::class.java),
                this,
            ) as Asciidoctor

        override fun invoke(
            proxy: Any,
            method: Method,
            args: Array<out Any?>?,
        ): Any =
            when (method.name) {
                "convert" -> {
                    options = requireNotNull(args)[1] as Options
                    failure?.let { throw it }
                    html
                }

                "toString" -> "RecordingAsciidoctor"
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                else -> throw UnsupportedOperationException("${method.name} is not supported by the recording engine")
            }
    }

    private fun tempDir(): File = Files.createTempDirectory("revealjs-renderer").toFile()

    private fun deckRequest(
        outputDir: File,
        options: RevealJsOptions = RevealJsOptions(),
        path: String = "/tmp/deck.adoc",
        assetsDir: File? = null,
        baseDir: File? = null,
    ): RevealJsRequest =
        RevealJsRequest(
            source = AsciiDocSource(text = "= Deck\n\n== Slide", path = path, baseDir = baseDir),
            outputDir = outputDir,
            options = options,
            assetsDir = assetsDir,
        )

    @Test
    fun `exposes the reference engine id and the full capability set`() {
        val renderer = AsciidoctorJRevealJsRenderer(RecordingAsciidoctor().engine)

        assertEquals(RevealJsEngineIds.ASCIIDOCTORJ, renderer.id)
        RevealJsOption.entries.forEach { option -> assertTrue(renderer.supports(option)) }
    }

    @Test
    fun `renders the html next to the output dir and names it after the source`() {
        val outputDir = tempDir()
        val recording = RecordingAsciidoctor(html = "<html>deck</html>")

        val result = AsciidoctorJRevealJsRenderer(recording.engine).render(deckRequest(outputDir))

        assertTrue(result.isRendered)
        assertEquals(File(outputDir, "deck.html"), result.htmlFile)
        assertEquals("<html>deck</html>", result.htmlFile.orFail().readText())
    }

    @Test
    fun `an in-memory source renders as index html`() {
        val outputDir = tempDir()
        val recording = RecordingAsciidoctor()

        val result =
            AsciidoctorJRevealJsRenderer(recording.engine)
                .render(deckRequest(outputDir, path = "<memory>"))

        assertEquals(File(outputDir, "index.html"), result.htmlFile)
    }

    @Test
    fun `maps the request to the revealjs backend with the catalog attributes`() {
        val recording = RecordingAsciidoctor()

        AsciidoctorJRevealJsRenderer(recording.engine)
            .render(
                deckRequest(
                    tempDir(),
                    options = RevealJsOptions(customCss = "talaria.css", imagesDir = "./images"),
                ),
            )

        val options = recording.options.orFail()
        assertEquals("revealjs", options.map()[Options.BACKEND])
        assertEquals(true, options.map()[Options.STANDALONE])
        assertEquals(SafeMode.UNSAFE.level, options.map()[Options.SAFE])

        val attributes = options.map()[Options.ATTRIBUTES] as Map<*, *>
        assertEquals("sky", attributes[RevealJsAttributeCatalog.REVEALJS_THEME])
        assertEquals("slide", attributes[RevealJsAttributeCatalog.REVEALJS_TRANSITION])
        assertEquals("talaria.css", attributes[RevealJsAttributeCatalog.CUSTOMCSS])
        assertEquals("./images", attributes[RevealJsAttributeCatalog.IMAGESDIR])
        assertEquals("1408", attributes[RevealJsAttributeCatalog.REVEALJS_WIDTH])
        assertEquals("792", attributes[RevealJsAttributeCatalog.REVEALJS_HEIGHT])
    }

    @Test
    fun `passes the source base dir when present`() {
        val recording = RecordingAsciidoctor()
        val baseDir = tempDir()

        AsciidoctorJRevealJsRenderer(recording.engine).render(deckRequest(tempDir(), baseDir = baseDir))

        assertEquals(baseDir.absolutePath, recording.options.orFail().map()[Options.BASEDIR])
    }

    @Test
    fun `copies the assets tree into the output dir`() {
        val outputDir = tempDir()
        val assetsDir = tempDir()
        val image = assetsDir.resolve("images/logo.svg")
        image.parentFile.mkdirs()
        image.writeText("<svg/>")
        assetsDir.resolve("talaria.css").writeText(".reveal {}")

        val result =
            AsciidoctorJRevealJsRenderer(RecordingAsciidoctor().engine)
                .render(deckRequest(outputDir, assetsDir = assetsDir))

        val relativeAssets = result.assets.map { file -> outputDir.toPath().relativize(file.toPath()).toString() }
        assertTrue(relativeAssets.contains("images/logo.svg"))
        assertTrue(relativeAssets.contains("talaria.css"))
        assertTrue(relativeAssets.contains("reveal.js/dist/reveal.js"))
        assertTrue(outputDir.resolve("images/logo.svg").isFile)
        assertTrue(outputDir.resolve("talaria.css").isFile)
    }

    @Test
    fun `copies the bundled reveal js runtime without consumer assets`() {
        val outputDir = tempDir()

        val result = AsciidoctorJRevealJsRenderer(RecordingAsciidoctor().engine).render(deckRequest(outputDir))

        val runtimeEntry = outputDir.resolve("reveal.js/dist/reveal.js")
        assertTrue(runtimeEntry.isFile)
        assertTrue(runtimeEntry.length() > 0)
        assertTrue(result.assets.any { file -> file.name == "reveal.css" })
        assertTrue(outputDir.resolve("reveal.js/LICENSE").isFile)
        assertTrue(outputDir.resolve("reveal.js/plugin/notes/notes.js").isFile)
        assertTrue(outputDir.resolve("reveal.js/plugin/zoom/zoom.js").isFile)
        assertTrue(outputDir.resolve("reveal.js/plugin/search/search.js").isFile)
    }

    @Test
    fun `a recoverable failure degrades instead of throwing`() {
        val outputDir = tempDir()
        val recording = RecordingAsciidoctor(failure = RuntimeException("converter not found"))

        val result = AsciidoctorJRevealJsRenderer(recording.engine).render(deckRequest(outputDir))

        assertTrue(result.isDegraded)
        assertTrue(result.degradationReason.orEmpty().contains("converter not found"))
        assertNull(result.htmlFile)
        assertFalse(outputDir.resolve("deck.html").exists())
    }

    @Test
    fun `a failure without a message still carries a reason`() {
        val recording = RecordingAsciidoctor(failure = RuntimeException())

        val result = AsciidoctorJRevealJsRenderer(recording.engine).render(deckRequest(tempDir()))

        assertTrue(result.isDegraded)
        assertTrue(result.degradationReason.orEmpty().isNotBlank())
    }

    @Test
    fun `an IO failure during the write degrades instead of throwing`() {
        val outputAsFile = tempDir().resolve("output")
        outputAsFile.writeText("not a directory")

        val result =
            AsciidoctorJRevealJsRenderer(RecordingAsciidoctor().engine)
                .render(deckRequest(outputAsFile))

        assertTrue(result.isDegraded)
        assertTrue(result.degradationReason.orEmpty().isNotBlank())
        assertNull(result.htmlFile)
    }

    @Test
    fun `the external gem home factory builds a usable renderer`() {
        val gemHome = RevealJsConverter.materializeGemHome(tempDir())

        val renderer = AsciidoctorJRevealJsRenderer.withConverterGemHome(gemHome)

        assertEquals(RevealJsEngineIds.ASCIIDOCTORJ, renderer.id)
        assertEquals(RevealJsCapabilities.ALL, renderer.capabilities)
    }

    private fun <T> T?.orFail(): T = requireNotNull(this) { "expected a value" }
}
