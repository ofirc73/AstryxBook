// Astryxbook, 2026
package com.astryx.book

/** m.facebook.com's pages as "Follow the phone's dark mode" meets them (read on the emulator 2026-12-30). */
object DarkModePages {
    /** One box's colour, as the page's style sheets give it: on its ::before. */
    fun paint(n: Int, color: String) =
        ".bg-s$n::before { content: ''; position: absolute; inset: 0; background-color: $color; z-index: -1; }"

    /** A dark page: a card on the page's dark ground, holding [content]. */
    fun dark(content: String = "", head: String = "") = page(
        "m bg-s1 dark-mode", "#242526", content,
        paint(1, "rgba(5, 5, 5, 1.0)") + paint(2, "rgba(36, 37, 38, 1.0)") + paint(3, "rgba(8, 102, 255, 1.0)") +
            paint(4, "rgba(0, 0, 0, 1.0)") + paint(5, "rgba(59, 60, 62, 1.0)") +
            ".otf-7544062282061765447::after { content: ''; position: absolute; inset: 0; background-color: #242526; z-index: -1; }" + head
    )

    /** A light page, its posts apart by a grey band. */
    fun light(content: String = "") = page(
        "m bg-s1", "#ffffff", content, paint(1, "rgba(188, 192, 196, 1.0)") + paint(2, "rgba(255, 255, 255, 1.0)")
    )

    private fun page(screen: String, themeColor: String, content: String, css: String) =
        "<html><head><meta name='viewport' content='width=device-width'><meta name='theme-color' content='$themeColor'>" +
            "<style>.m { position: relative; z-index: 0; } $css</style></head><body style='margin:0'>" +
            "<div data-mcomponent='MScreen' id='screen' data-screen-id='1' class='$screen' style='min-height:100vh;'>" +
            "<div id='card' class='m bg-s2' style='min-height:300px;'>$content</div></div>" +
            "<script>window.__testPage = true;</script></body></html>"

    /** The colour element [id] is painted with, on its ::before or its ::after. */
    fun paintJs(id: String, pseudo: String = "::before") = "getComputedStyle(document.getElementById('$id'), '$pseudo').backgroundColor"
}
