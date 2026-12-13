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
    const val CUSTOMCSS: String = "customcss"
    const val REVEALJS_TRANSITION: String = "revealjs_transition"
    const val REVEALJS_HISTORY: String = "revealjs_history"
    const val REVEALJS_SLIDENUMBER: String = "revealjs_slidenumber"
    const val REVEALJS_CONTROLS: String = "revealjs_controls"
    const val REVEALJS_CONTROLS_LAYOUT: String = "revealjs_controlslayout"
    const val REVEALJS_FRAGMENT_IN_URL: String = "revealjs_fragmentinurl"
    const val REVEALJS_WIDTH: String = "revealjs_width"
    const val REVEALJS_HEIGHT: String = "revealjs_height"

    private val optionAttributes: Map<RevealJsOption, List<String>> =
        mapOf(
            RevealJsOption.THEME to listOf(REVEALJS_THEME),
            RevealJsOption.TRANSITION to listOf(REVEALJS_TRANSITION),
            RevealJsOption.SLIDE_NUMBER to listOf(REVEALJS_SLIDENUMBER),
            RevealJsOption.WIDTH_HEIGHT to listOf(REVEALJS_WIDTH, REVEALJS_HEIGHT),
            RevealJsOption.CONTROLS to listOf(REVEALJS_CONTROLS),
            RevealJsOption.CONTROLS_LAYOUT to listOf(REVEALJS_CONTROLS_LAYOUT),
            RevealJsOption.HISTORY to listOf(REVEALJS_HISTORY),
            RevealJsOption.FRAGMENT_IN_URL to listOf(REVEALJS_FRAGMENT_IN_URL),
            RevealJsOption.CUSTOM_CSS to listOf(CUSTOMCSS),
            RevealJsOption.IMAGES_DIR to listOf(IMAGESDIR),
            RevealJsOption.SYNTAX_HIGHLIGHTING to listOf(SOURCE_HIGHLIGHTER),
            RevealJsOption.TOC to listOf(TOC),
            RevealJsOption.ICONS to listOf(ICONS),
            RevealJsOption.DOC_INFO to listOf(DOCINFO),
        )

    /**
     * Attribute keys driven by [option]. [RevealJsOption.WIDTH_HEIGHT] yields
     * two keys because a single option carries the two viewport dimensions.
     */
    fun attributeKeys(option: RevealJsOption): List<String> = optionAttributes.getValue(option)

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
            options.customCss?.let { put(CUSTOMCSS, it) }
            options.imagesDir?.let { put(IMAGESDIR, it) }
            put(SOURCE_HIGHLIGHTER, options.syntaxHighlighter)
            put(TOC, options.toc)
            put(ICONS, options.icons)
            put(DOCINFO, options.docInfo)
        }
}
