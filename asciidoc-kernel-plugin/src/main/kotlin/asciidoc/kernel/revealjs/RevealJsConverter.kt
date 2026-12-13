package asciidoc.kernel.revealjs

import java.io.File
import java.io.InputStream

/**
 * The pinned `asciidoctor-revealjs` converter embedded in the kernel resources.
 *
 * The gem is not published as a JVM artifact and the legacy Gradle plugin
 * installed it at build time. To keep the renderer usable without a Ruby tool
 * chain, the converter (`lib/` + `templates/` + a dependency-free gemspec) is
 * vendored as a gem home and materialized on demand for AsciidoctorJ.
 *
 * The converter is distributed under the MIT license (see `LICENSE.adoc`).
 */
object RevealJsConverter {
    const val VERSION: String = "5.2.0"

    const val RESOURCE_ROOT: String = "asciidoc/kernel/revealjs/converter"

    private const val INDEX_RESOURCE: String = "$RESOURCE_ROOT/converter-index.txt"

    /** The gem home entries to materialize, relative to the gem home root. */
    fun entries(): List<String> {
        val index =
            readText(INDEX_RESOURCE)
                ?: throw RevealJsException("bundled asciidoctor-revealjs index is missing ($INDEX_RESOURCE)")
        return index
            .lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toList()
    }

    /** The cache location used by [cachedGemHome]. */
    fun defaultGemHome(): File {
        val cacheRoot = File(System.getProperty("java.io.tmpdir"), "asciidoc-kernel-revealjs")
        return cacheRoot.resolve("$VERSION/gem-home")
    }

    /** Materializes the gem home once, then reuses it across engines and renders. */
    fun cachedGemHome(): File {
        val gemHome = defaultGemHome()
        if (!isMaterialized(gemHome)) materializeGemHome(gemHome)
        return gemHome
    }

    /** Writes every [entries] file under [gemHome] and returns the gem home. */
    fun materializeGemHome(gemHome: File): File {
        entries().forEach { entry ->
            val target = gemHome.resolve(entry)
            target.parentFile?.mkdirs()
            val input =
                openStream("$RESOURCE_ROOT/$entry")
                    ?: throw RevealJsException("bundled asciidoctor-revealjs entry '$entry' is missing")
            input.use { stream ->
                target.outputStream().use { output -> stream.copyTo(output) }
            }
        }
        return gemHome
    }

    private fun isMaterialized(gemHome: File): Boolean =
        gemHome.resolve("specifications/asciidoctor-revealjs-$VERSION.gemspec").isFile &&
            gemHome.resolve("gems/asciidoctor-revealjs-$VERSION/lib/asciidoctor-revealjs.rb").isFile

    private fun readText(path: String): String? {
        val stream = openStream(path) ?: return null
        return stream.use { input -> input.reader(Charsets.UTF_8).readText() }
    }

    private fun openStream(path: String): InputStream? = javaClass.classLoader.getResourceAsStream(path)
}
