package asciidoc.kernel.revealjs

/**
 * The single source of truth mapping [RevealJsOptions] onto AsciiDoc
 * attributes consumed by the Reveal.js converter.
 *
 * The mapping is pure: no engine, no file system, no Gradle. Dynamic
 * consumer attributes (`build-gradle`, `endpoint-url`) and document-level
 * attributes (`setanchors`, `idprefix`, `idseparator`, `coderay-css`) are
 * exposed as constants for consumers to merge, but are never produced by
 * [attributes] because they do not derive from an option value.
 */
object RevealJsAttributeCatalog {
    const val SOURCE_HIGHLIGHTER: String = "source-highlighter"
    const val CODERAY_CSS: String = "coderay-css"
    const val IMAGESDIR: String = "imagesdir"
    const val TOC: String = "toc"
    const val ICONS: String = "icons"
    const val SETANCHORS: String = "setanchors"
    const val IDPREFIX: String = "idprefix"
    const val IDSEPARATOR: String = "idseparator"
    const val DOCINFO: String = "docinfo"
    const val BUILD_GRADLE: String = "build-gradle"
    const val ENDPOINT_URL: String = "endpoint-url"
    const val REVEALJS_THEME: String = "revealjs_theme"
    const val REVEALJS_CUSTOMCSS: String = "revealjs_customcss"
    const val REVEALJS_TRANSITION: String = "revealjs_transition"
    const val REVEALJS_HISTORY: String = "revealjs_history"
    const val REVEALJS_SLIDENUMBER: String = "revealjs_slideNumber"
    const val REVEALJS_CONTROLS: String = "revealjs_controls"
    const val REVEALJS_CONTROLS_LAYOUT: String = "revealjs_controlsLayout"
    const val REVEALJS_FRAGMENT_IN_URL: String = "revealjs_fragmentInURL"
    const val REVEALJS_WIDTH: String = "revealjs_width"
    const val REVEALJS_HEIGHT: String = "revealjs_height"

    /**
     * Attribute keys driven by [option]. [RevealJsOption.WIDTH_HEIGHT] yields
     * two keys because a single option carries the two viewport dimensions.
     */
    fun attributeKeys(option: RevealJsOption): List<String> =
        when (option) {
            RevealJsOption.THEME -> listOf(REVEALJS_THEME)
            RevealJsOption.TRANSITION -> listOf(REVEALJS_TRANSITION)
            RevealJsOption.SLIDE_NUMBER -> listOf(REVEALJS_SLIDENUMBER)
            RevealJsOption.WIDTH_HEIGHT -> listOf(REVEALJS_WIDTH, REVEALJS_HEIGHT)
            RevealJsOption.CONTROLS -> listOf(REVEALJS_CONTROLS)
            RevealJsOption.CONTROLS_LAYOUT -> listOf(REVEALJS_CONTROLS_LAYOUT)
            RevealJsOption.HISTORY -> listOf(REVEALJS_HISTORY)
            RevealJsOption.FRAGMENT_IN_URL -> listOf(REVEALJS_FRAGMENT_IN_URL)
            RevealJsOption.CUSTOM_CSS -> listOf(REVEALJS_CUSTOMCSS)
            RevealJsOption.IMAGES_DIR -> listOf(IMAGESDIR)
            RevealJsOption.SYNTAX_HIGHLIGHTING -> listOf(SOURCE_HIGHLIGHTER)
            RevealJsOption.TOC -> listOf(TOC)
            RevealJsOption.ICONS -> listOf(ICONS)
            RevealJsOption.DOC_INFO -> listOf(DOCINFO)
        }

    /**
     * Renders [options] as the AsciiDoc attribute map. Optional values are
     * omitted when `null`, and booleans use the lowercase AsciiDoc form.
     */
    fun attributes(options: RevealJsOptions): Map<String, String> =
        buildMap {
            put(REVEALJS_THEME, options.theme)
            put(REVEALJS_TRANSITION, options.transition)
            put(REVEALJS_SLIDENUMBER, options.slideNumber)
            put(REVEALJS_WIDTH, options.width.toString())
            put(REVEALJS_HEIGHT, options.height.toString())
            put(REVEALJS_CONTROLS, options.controls.toString())
            put(REVEALJS_CONTROLS_LAYOUT, options.controlsLayout)
            put(REVEALJS_HISTORY, options.history.toString())
            put(REVEALJS_FRAGMENT_IN_URL, options.fragmentInURL.toString())
            options.customCss?.let { put(REVEALJS_CUSTOMCSS, it) }
            options.imagesDir?.let { put(IMAGESDIR, it) }
            put(SOURCE_HIGHLIGHTER, options.syntaxHighlighter)
            put(TOC, options.toc)
            put(ICONS, options.icons)
            put(DOCINFO, options.docInfo)
        }
}
