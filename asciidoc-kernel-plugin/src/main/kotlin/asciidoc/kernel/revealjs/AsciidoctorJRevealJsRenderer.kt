package asciidoc.kernel.revealjs

import org.asciidoctor.Asciidoctor
import org.asciidoctor.Attributes
import org.asciidoctor.Options
import org.asciidoctor.SafeMode
import org.asciidoctor.jruby.AsciidoctorJRuby
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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
class AsciidoctorJRevealJsRenderer internal constructor(
    private val asciidoctor: Asciidoctor = Asciidoctor.Factory.create(),
) : RevealJsRenderer {
    override val id: String = RevealJsEngineIds.ASCIIDOCTORJ

    override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

    @Suppress("TooGenericExceptionCaught")
    override fun render(request: RevealJsRequest): RevealJsResult {
        val htmlFile = request.outputDir.resolve(htmlFileName(request.source.path))
        return try {
            val html = asciidoctor.convert(request.source.text, optionsFor(request))
            request.outputDir.mkdirs()
            htmlFile.writeText(html, Charsets.UTF_8)
            RevealJsResult.rendered(htmlFile, copyAssets(request.assetsDir, request.outputDir))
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

    private fun copyAssets(
        assetsDir: File?,
        outputDir: File,
    ): List<File> {
        val copied = sortedMapOf<String, File>()
        RevealJsRuntime.copyTo(outputDir).forEach { file ->
            copied[relativePath(outputDir, file)] = file
        }
        if (assetsDir != null && assetsDir.isDirectory) {
            val root = assetsDir.toPath()
            Files.walk(root).use { paths ->
                paths
                    .filter { Files.isRegularFile(it) }
                    .sorted()
                    .forEach { source ->
                        val relative = root.relativize(source)
                        val target = outputDir.toPath().resolve(relative)
                        Files.createDirectories(target.parent)
                        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING)
                        copied[relative.toString()] = target.toFile()
                    }
            }
        }
        return copied.values.toList()
    }

    private fun relativePath(
        outputDir: File,
        file: File,
    ): String = outputDir.toPath().relativize(file.toPath()).toString()

    private fun reasonOf(failure: Exception): String {
        val message = failure.message
        return message?.takeIf { it.isNotBlank() }
            ?: "asciidoctorj reveal.js rendering failed (${failure.javaClass.simpleName})"
    }

    private fun htmlFileName(path: String): String {
        if (path.isBlank() || path == IN_MEMORY_PATH) return "index.html"
        val name = File(path).name
        val base = name.substringBeforeLast('.', name)
        return if (base.isBlank()) "index.html" else "$base.html"
    }

    companion object {
        const val BACKEND = "revealjs"
        const val IN_MEMORY_PATH = "<memory>"

        /** A renderer using the vendored converter, ready to render without a Ruby tool chain. */
        fun withBundledConverter(): AsciidoctorJRevealJsRenderer =
            AsciidoctorJRevealJsRenderer(
                AsciidoctorJRuby.Factory.create(RevealJsConverter.cachedGemHome().absolutePath),
            )

        /** A renderer using an externally prepared AsciidoctorJ gem home. */
        fun withConverterGemHome(gemHome: File): AsciidoctorJRevealJsRenderer =
            AsciidoctorJRevealJsRenderer(AsciidoctorJRuby.Factory.create(gemHome.absolutePath))
    }
}
