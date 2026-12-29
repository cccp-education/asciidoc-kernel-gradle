package asciidoc.kernel.revealjs

import asciidoc.kernel.AsciiDocSource
import java.io.File

/**
 * A self-contained Reveal.js rendering request.
 *
 * [source] carries the AsciiDoc text (and its include base). [options] are the
 * consumer's explicit values; [source]'s own attributes are merged beneath the
 * catalog so an explicit option always wins. [outputDir] is where the renderer
 * writes the HTML and its assets, and [assetsDir] is the optional source of
 * images and stylesheets to copy alongside.
 */
public data class RevealJsRequest(
    val source: AsciiDocSource,
    val outputDir: File,
    val options: RevealJsOptions = RevealJsOptions(),
    val assetsDir: File? = null,
    val language: String = "en",
) {
    init {
        require(outputDir.path.isNotBlank()) { "outputDir path must not be blank" }
        require(language.isNotBlank()) { "language must not be blank" }
        require(assetsDir == null || assetsDir.path.isNotBlank()) { "assetsDir path must not be blank" }
    }

    /**
     * The effective AsciiDoc attributes: the document's own attributes first,
     * then the catalog projection of [options] (which therefore wins).
     */
    public fun attributes(): Map<String, String> = source.attributes + RevealJsAttributeCatalog.attributes(options)
}
