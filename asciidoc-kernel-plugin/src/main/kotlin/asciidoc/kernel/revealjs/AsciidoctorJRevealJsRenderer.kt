package asciidoc.kernel.revealjs

import org.asciidoctor.Asciidoctor
import org.asciidoctor.Attributes
import org.asciidoctor.Options
import org.asciidoctor.SafeMode
import org.asciidoctor.jruby.AsciidoctorJRuby
import java.io.File

/**
 * The reference Reveal.js engine adapter.
 *
 * It converts the neutral [RevealJsRequest] into an AsciidoctorJ call using the
 * `revealjs` backend, then writes the returned HTML into
 * [RevealJsRequest.outputDir] and copies [RevealJsRequest.assetsDir] alongside.
 * The engine is an internal detail: consumers use [withBundledConverter]
 * (vendored converter + runtime) or [withConverterGemHome] (external gem home).
 * The kernel never fetches gems or runs a process.
 *
 * A recoverable failure (missing converter, malformed source, I/O error) never
 * throws: it returns [RevealJsOutcome.Degraded].
 */
public class AsciidoctorJRevealJsRenderer internal constructor(
    private val asciidoctor: Asciidoctor = Asciidoctor.Factory.create(),
) : RevealJsRenderer {
    override val id: String = RevealJsEngineIds.ASCIIDOCTORJ

    override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

    @Suppress("TooGenericExceptionCaught")
    override fun render(request: RevealJsRequest): RevealJsResult {
        val htmlFile = request.outputDir.resolve(RevealJsFiles.htmlFileName(request.source.path))
        return try {
            val html = asciidoctor.convert(request.source.text, optionsFor(request))
            request.outputDir.mkdirs()
            htmlFile.writeText(html, Charsets.UTF_8)
            RevealJsResult.rendered(htmlFile, RevealJsFiles.copyAssets(request.assetsDir, request.outputDir))
        } catch (failure: Exception) {
            RevealJsResult.degraded(reasonOf(failure), htmlFile.takeIf { it.isFile })
        }
    }

    private fun optionsFor(request: RevealJsRequest): Options {
        val attributes = Attributes.builder().build()
        attributes.setAttributes(attributeValues(request))
        val builder =
            Options
                .builder()
                .backend(BACKEND)
                .standalone(true)
                .safe(SafeMode.UNSAFE)
                .attributes(attributes)
        request.source.baseDir?.let { builder.baseDir(it) }
        return builder.build()
    }

    private fun attributeValues(request: RevealJsRequest): HashMap<String, Any> {
        val values = HashMap<String, Any>()
        request.attributes().forEach { (key, value) -> values[key] = value }
        return values
    }

    private fun reasonOf(failure: Exception): String {
        val message = failure.message
        return message?.takeIf { it.isNotBlank() }
            ?: "asciidoctorj reveal.js rendering failed (${failure.javaClass.simpleName})"
    }

    public companion object {
        public const val BACKEND: String = "revealjs"

        /** A renderer using the vendored converter, ready to render without a Ruby tool chain. */
        public fun withBundledConverter(): AsciidoctorJRevealJsRenderer =
            AsciidoctorJRevealJsRenderer(
                AsciidoctorJRuby.Factory.create(RevealJsConverter.cachedGemHome().absolutePath),
            )

        /** A renderer using an externally prepared AsciidoctorJ gem home. */
        public fun withConverterGemHome(gemHome: File): AsciidoctorJRevealJsRenderer =
            AsciidoctorJRevealJsRenderer(AsciidoctorJRuby.Factory.create(gemHome.absolutePath))
    }
}
