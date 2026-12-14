package asciidoc.kernel.revealjs

/**
 * One Reveal.js rendering knob exposed by the engine-neutral contract.
 *
 * The enum is the vocabulary shared by [RevealJsOptions] (the values),
 * [RevealJsAttributeCatalog] (the AsciiDoc attribute mapping) and
 * [RevealJsCapabilities] (what an engine can prove).
 */
enum class RevealJsOption {
    THEME,
    TRANSITION,
    SLIDE_NUMBER,
    WIDTH_HEIGHT,
    CONTROLS,
    CONTROLS_LAYOUT,
    HISTORY,
    FRAGMENT_IN_URL,
    CUSTOM_CSS,
    IMAGES_DIR,
    SYNTAX_HIGHLIGHTING,
    TOC,
    ICONS,
    DOC_INFO,
}

/**
 * Immutable Reveal.js rendering options.
 *
 * Defaults mirror the `slider` consumer so the migration to the neutral
 * renderer port is a no-op for existing decks. [customCss] and [imagesDir] are
 * optional: a `null` value means "let the consumer document decide", and the
 * attribute catalog omits the key entirely.
 */
data class RevealJsOptions(
    val theme: String = DEFAULT_THEME,
    val transition: String = DEFAULT_TRANSITION,
    val slideNumber: String = DEFAULT_SLIDE_NUMBER,
    val width: Int = DEFAULT_WIDTH,
    val height: Int = DEFAULT_HEIGHT,
    val controls: Boolean = DEFAULT_CONTROLS,
    val controlsLayout: String = DEFAULT_CONTROLS_LAYOUT,
    val history: Boolean = DEFAULT_HISTORY,
    val fragmentInURL: Boolean = DEFAULT_FRAGMENT_IN_URL,
    val customCss: String? = null,
    val imagesDir: String? = null,
    val syntaxHighlighter: String = DEFAULT_SYNTAX_HIGHLIGHTER,
    val toc: String = DEFAULT_TOC,
    val icons: String = DEFAULT_ICONS,
    val docInfo: String = DEFAULT_DOC_INFO,
) {
    init {
        require(theme.isNotBlank()) { "theme must not be blank" }
        require(width > 0) { "width must be positive, was $width" }
        require(height > 0) { "height must be positive, was $height" }
        require(transition in TRANSITIONS) { "unknown transition '$transition' (expected one of $TRANSITIONS)" }
        require(slideNumber in SLIDE_NUMBERS) { "unknown slide number '$slideNumber' (expected one of $SLIDE_NUMBERS)" }
        require(controlsLayout in CONTROLS_LAYOUTS) {
            "unknown controls layout '$controlsLayout' (expected one of $CONTROLS_LAYOUTS)"
        }
        require(customCss == null || customCss.isNotBlank()) { "customCss must not be whitespace-only" }
        require(imagesDir == null || imagesDir.isNotBlank()) { "imagesDir must not be whitespace-only" }
        require(syntaxHighlighter.isEmpty() || syntaxHighlighter.isNotBlank()) {
            "syntaxHighlighter must be empty or non-blank"
        }
        require(toc in TOC_PLACEMENTS) { "unknown toc placement '$toc' (expected one of $TOC_PLACEMENTS)" }
        require(icons in ICONS_MODES) { "unknown icons mode '$icons' (expected one of $ICONS_MODES)" }
        require(docInfo in DOC_INFO_MODES) { "unknown docinfo mode '$docInfo' (expected one of $DOC_INFO_MODES)" }
    }

    companion object {
        const val DEFAULT_THEME: String = "sky"
        const val DEFAULT_TRANSITION: String = "slide"
        const val DEFAULT_SLIDE_NUMBER: String = "c/t"
        const val DEFAULT_WIDTH: Int = 1408
        const val DEFAULT_HEIGHT: Int = 792
        const val DEFAULT_CONTROLS: Boolean = true
        const val DEFAULT_CONTROLS_LAYOUT: String = "edges"
        const val DEFAULT_HISTORY: Boolean = true
        const val DEFAULT_FRAGMENT_IN_URL: Boolean = true
        const val DEFAULT_SYNTAX_HIGHLIGHTER: String = "coderay"
        const val DEFAULT_TOC: String = "left"
        const val DEFAULT_ICONS: String = "font"
        const val DEFAULT_DOC_INFO: String = "shared"

        val TRANSITIONS: Set<String> = setOf("none", "fade", "slide", "convex", "concave", "zoom")
        val SLIDE_NUMBERS: Set<String> = setOf("false", "true", "h.v", "h/v", "c", "c/t", "t")
        val CONTROLS_LAYOUTS: Set<String> = setOf("bottom-right", "edges")
        val TOC_PLACEMENTS: Set<String> = setOf("", "auto", "left", "right", "preamble", "macro")
        val ICONS_MODES: Set<String> = setOf("", "font", "image")
        val DOC_INFO_MODES: Set<String> = setOf("", "shared", "private", "shared-head")

        /** The consumer-facing default snapshot. */
        val DEFAULTS: RevealJsOptions = RevealJsOptions()
    }
}
