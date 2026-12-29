package asciidoc.kernel.revealjs

import org.markup.poet.asciidoc.asg.AsgDocument
import org.markup.poet.asciidoc.asg.plainText
import org.markup.poet.asciidoc.parser.DefaultAsciidocParser
import org.markup.poet.asciidoc.parser.ParseOptions
import org.markup.poet.asciidoc.render.BlockRenderer
import org.markup.poet.asciidoc.render.CssMode
import org.markup.poet.asciidoc.render.DefaultBlockRenderer
import org.markup.poet.asciidoc.render.DefaultHtmlBuilder
import org.markup.poet.asciidoc.render.DefaultHtmlEscaper
import org.markup.poet.asciidoc.render.DefaultHtmlRenderer
import org.markup.poet.asciidoc.render.DefaultInlineRenderer
import org.markup.poet.asciidoc.render.DocumentTemplate
import org.markup.poet.asciidoc.render.HtmlRenderer
import org.markup.poet.asciidoc.render.InlineRenderer
import org.markup.poet.asciidoc.render.OutputOptions
import org.markup.poet.asciidoc.render.RenderConfig
import org.markup.poet.asciidoc.render.RenderContext
import java.io.File

/**
 * Experimental `asciidoc-kmp` Reveal.js adapter.
 *
 * The parser produces the ASG, the vendor HTML renderer produces semantic HTML,
 * and a [RevealJsDocumentTemplate] wraps the slides in a Reveal.js document
 * (theme, transition, slide number, controls, viewport, custom CSS) and adds
 * the `Reveal.initialize(...)` call. The runtime and assets are delivered like
 * the reference adapter.
 *
 * The option surface is capability-gated: syntax highlighting, TOC, icons and
 * docinfo are not provided by this engine, so a request using them returns
 * [RevealJsOutcome.Degraded] instead of silently ignoring them.
 */
public class AsciidocKmpRevealJsRenderer internal constructor(
    private val htmlRenderer: HtmlRenderer = defaultHtmlRenderer(),
) : RevealJsRenderer {
    override val id: String = RevealJsEngineIds.ASCIIDOC_KMP

    override val capabilities: RevealJsCapabilities =
        RevealJsCapabilities(
            syntaxHighlighting = false,
            toc = false,
            icons = false,
            docInfo = false,
            speakerNotes = false,
        )

    @Suppress("TooGenericExceptionCaught")
    override fun render(request: RevealJsRequest): RevealJsResult {
        val htmlFile = request.outputDir.resolve(RevealJsFiles.htmlFileName(request.source.path))
        val unsupported = unsupportedOptions(request.options)
        return try {
            val parsed =
                DefaultAsciidocParser().parse(
                    request.source.text,
                    ParseOptions(
                        path = request.source.path,
                        attributes = request.attributes(),
                        readFile = { path -> readInclude(path, request.source.baseDir) },
                        maxIncludeDepth = MAX_INCLUDE_DEPTH,
                    ),
                )
            val config =
                RenderConfig(
                    outputOptions =
                        OutputOptions(
                            standalone = true,
                            cssMode = CssMode.NONE,
                            includeMetadata = false,
                            includeToc = false,
                            language = request.language,
                        ),
                    documentTemplate = RevealJsDocumentTemplate(request.options),
                )
            val html = htmlRenderer.render(parsed.document, config).getOrThrow()
            request.outputDir.mkdirs()
            htmlFile.writeText(html, Charsets.UTF_8)
            val assets = RevealJsFiles.copyAssets(request.assetsDir, request.outputDir)
            if (unsupported.isEmpty()) {
                RevealJsResult.rendered(htmlFile, assets)
            } else {
                RevealJsResult.degraded(
                    "asciidoc-kmp does not support: ${unsupported.joinToString()}",
                    htmlFile = htmlFile,
                    assets = assets,
                )
            }
        } catch (failure: Exception) {
            RevealJsResult.degraded(reasonOf(failure), htmlFile.takeIf { it.isFile })
        }
    }

    private fun readInclude(
        path: String,
        baseDir: File?,
    ): String? =
        baseDir
            ?.resolve(path)
            ?.takeIf { it.isFile }
            ?.readText()

    private fun unsupportedOptions(options: RevealJsOptions): List<String> =
        buildList {
            if (options.syntaxHighlighter.isNotEmpty()) add("syntaxHighlighting='${options.syntaxHighlighter}'")
            if (options.toc.isNotEmpty()) add("toc='${options.toc}'")
            if (options.icons.isNotEmpty()) add("icons='${options.icons}'")
            if (options.docInfo.isNotEmpty()) add("docInfo='${options.docInfo}'")
        }

    private fun reasonOf(failure: Exception): String {
        val message = failure.message
        return message?.takeIf { it.isNotBlank() }
            ?: "asciidoc-kmp reveal.js rendering failed (${failure.javaClass.simpleName})"
    }

    public companion object {
        private const val MAX_INCLUDE_DEPTH = 8

        /** A renderer using the HTML renderer shipped with asciidoc-kmp. */
        public fun withBundledRenderer(): AsciidocKmpRevealJsRenderer = AsciidocKmpRevealJsRenderer()

        private fun defaultHtmlRenderer(): HtmlRenderer {
            val builder = DefaultHtmlBuilder(DefaultHtmlEscaper())
            val inline: InlineRenderer = DefaultInlineRenderer(builder)
            val block: BlockRenderer = DefaultBlockRenderer(builder, inline)
            return DefaultHtmlRenderer(block, inline)
        }
    }
}

/**
 * Reveal.js document template for the `asciidoc-kmp` HTML renderer.
 *
 * The rendered body is placed inside `.reveal > .slides`; section elements
 * become slides (nested sections become vertical slides) as Reveal.js expects.
 */
internal class RevealJsDocumentTemplate(
    private val options: RevealJsOptions,
) : DocumentTemplate {
    override fun generateDocument(
        bodyContent: String,
        document: AsgDocument,
        config: RenderConfig,
        context: RenderContext,
    ): String {
        val title = plainText(document.header?.title ?: emptyList())
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"${escape(config.outputOptions.language)}\">")
            appendLine("<head>")
            appendLine("<meta charset=\"utf-8\">")
            appendLine("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
            if (title.isNotBlank()) appendLine("<title>${escape(title)}</title>")
            appendLine("<link rel=\"stylesheet\" href=\"reveal.js/dist/reset.css\">")
            appendLine("<link rel=\"stylesheet\" href=\"reveal.js/dist/reveal.css\">")
            val themeStylesheet = "reveal.js/dist/theme/${escape(options.theme)}.css"
            appendLine("<link rel=\"stylesheet\" href=\"$themeStylesheet\" id=\"theme\">")
            options.customCss?.let { appendLine("<link rel=\"stylesheet\" href=\"${escape(it)}\">") }
            appendLine("</head>")
            appendLine("<body>")
            appendLine("<div class=\"reveal\">")
            appendLine("<div class=\"slides\">")
            appendLine(applyImagesDir(bodyContent))
            appendLine("</div>")
            appendLine("</div>")
            appendLine("<script src=\"reveal.js/dist/reveal.js\"></script>")
            appendLine("<script>Reveal.initialize(${initializeOptions()});</script>")
            appendLine("</body>")
            appendLine("</html>")
        }
    }

    private fun initializeOptions(): String =
        buildString {
            append("{")
            append("controls: ${options.controls}, ")
            append("controlsLayout: '${escape(options.controlsLayout)}', ")
            append("progress: true, ")
            append("slideNumber: ${slideNumberValue()}, ")
            append("history: ${options.history}, ")
            append("fragmentInURL: ${options.fragmentInURL}, ")
            append("transition: '${escape(options.transition)}', ")
            append("width: ${options.width}, ")
            append("height: ${options.height}")
            append("}")
        }

    private fun slideNumberValue(): String = if (options.slideNumber == "false") "false" else "'${escape(options.slideNumber)}'"

    private fun applyImagesDir(body: String): String {
        val imagesDir = options.imagesDir?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: return body
        val imagePattern = Regex("(<img\\s+src=\")([^\"]+)(\")")
        return imagePattern.replace(body) { match ->
            val source = match.groupValues[2]
            val alreadyPrefixed =
                source.startsWith("http://") ||
                    source.startsWith("https://") ||
                    source.startsWith("/") ||
                    source.startsWith("data:") ||
                    source == imagesDir ||
                    source.startsWith("$imagesDir/")
            val target = if (alreadyPrefixed) source else "$imagesDir/$source"
            match.groupValues[1] + target + match.groupValues[3]
        }
    }

    private fun escape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
}
