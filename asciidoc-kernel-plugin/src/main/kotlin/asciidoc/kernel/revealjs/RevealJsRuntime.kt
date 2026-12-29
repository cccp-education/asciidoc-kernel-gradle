package asciidoc.kernel.revealjs

import java.io.File
import java.io.InputStream

/**
 * The pinned Reveal.js runtime embedded in the kernel resources.
 *
 * The `asciidoctor-revealjs` gem renders HTML but does not ship the Reveal.js
 * runtime, and the legacy Gradle plugin used to download it from GitHub. To
 * keep the renderer self-contained (offline, deterministic goldens) the runtime
 * is vendored under [RESOURCE_ROOT] and copied next to the generated HTML.
 *
 * The runtime is distributed under the MIT license (see `reveal.js/LICENSE`).
 */
public object RevealJsRuntime {
    public const val VERSION: String = "5.2.1"

    public const val RESOURCE_ROOT: String = "asciidoc/kernel/revealjs/runtime"

    private const val INDEX_RESOURCE: String = "$RESOURCE_ROOT/runtime-index.txt"
    private const val VERSION_RESOURCE: String = "$RESOURCE_ROOT/VERSION"

    /** The files to copy, relative to [RESOURCE_ROOT]. */
    public fun entries(): List<String> {
        val index =
            readText(INDEX_RESOURCE)
                ?: throw RevealJsException("bundled Reveal.js runtime index is missing ($INDEX_RESOURCE)")
        return index
            .lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toList()
    }

    /** The version recorded in the bundled runtime metadata. */
    public fun recordedVersion(): String =
        readText(VERSION_RESOURCE)?.trim()
            ?: throw RevealJsException("bundled Reveal.js runtime version is missing ($VERSION_RESOURCE)")

    /** Copies every [entries] file under [outputDir] and returns the written files. */
    public fun copyTo(outputDir: File): List<File> =
        entries().map { entry ->
            val target = outputDir.resolve(entry)
            target.parentFile?.mkdirs()
            val input =
                openStream("$RESOURCE_ROOT/$entry")
                    ?: throw RevealJsException("bundled Reveal.js runtime entry '$entry' is missing")
            input.use { stream ->
                target.outputStream().use { output -> stream.copyTo(output) }
            }
            target
        }

    private fun readText(path: String): String? {
        val stream = openStream(path) ?: return null
        return stream.use { input -> input.reader(Charsets.UTF_8).readText() }
    }

    private fun openStream(path: String): InputStream? = javaClass.classLoader.getResourceAsStream(path)
}
