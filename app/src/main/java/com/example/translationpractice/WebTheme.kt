package com.example.translationpractice

/**
 * 将手机端主题颜色映射为网页使用的 CSS 变量。
 */
object WebTheme {

    const val PLACEHOLDER = "/*__THEME_VARS__*/"

    fun cssVariables(themeId: String): String = when (themeId) {
        ThemeManager.THEME_DARK -> declarations(
            "--primary" to "#bb86fc",
            "--primary-dark" to "#9a6ae6",
            "--primary-soft" to "rgba(187, 134, 252, 0.3)",
            "--on-primary" to "#000000",
            "--danger" to "#ff6b6b",
            "--danger-border" to "#6b3a3a",
            "--danger-bg" to "rgba(255, 107, 107, 0.15)",
            "--success" to "#66bb6a",
            "--border" to "#5c5c66",
            "--bg" to "#121212",
            "--surface" to "#1e1e1e",
            "--surface-alt" to "#252525",
            "--surface-hover" to "#2b2b2b",
            "--text" to "#e6e1e5",
            "--muted" to "#b0aeb3",
            "color-scheme" to "dark",
        )
        ThemeManager.THEME_MORI_SOFT -> declarations(
            "--primary" to "#2f7d4a",
            "--primary-dark" to "#24633a",
            "--primary-soft" to "rgba(47, 125, 74, 0.25)",
            "--on-primary" to "#ffffff",
            "--danger" to "#b3261e",
            "--danger-border" to "#e0b4b0",
            "--danger-bg" to "#f7e5e3",
            "--success" to "#2f7d4a",
            "--border" to "#b5d7bc",
            "--bg" to "#e2f2e5",
            "--surface" to "#fbfefb",
            "--surface-alt" to "#f1f8f2",
            "--surface-hover" to "#eef6ef",
            "--text" to "#12220f",
            "--muted" to "#334d38",
            "color-scheme" to "light",
        )
        ThemeManager.THEME_MORI_FOREST -> declarations(
            "--primary" to "#2f7d4a",
            "--primary-dark" to "#143a1f",
            "--primary-soft" to "rgba(47, 125, 74, 0.25)",
            "--on-primary" to "#ffffff",
            "--danger" to "#b3261e",
            "--danger-border" to "#8f5c58",
            "--danger-bg" to "rgba(179, 38, 30, 0.14)",
            "--success" to "#1f5e2b",
            "--border" to "#74a37d",
            "--bg" to "#a9d2ae",
            "--surface" to "#c8e4cc",
            "--surface-alt" to "#b7d9bb",
            "--surface-hover" to "#b0d5b5",
            "--text" to "#0e1e10",
            "--muted" to "#2b4632",
            "color-scheme" to "light",
        )
        else -> declarations(
            "--primary" to "#6200ee",
            "--primary-dark" to "#4a00b0",
            "--primary-soft" to "rgba(98, 0, 238, 0.25)",
            "--on-primary" to "#ffffff",
            "--danger" to "#d32f2f",
            "--danger-border" to "#f0c4c4",
            "--danger-bg" to "#fdecec",
            "--success" to "#2e7d32",
            "--border" to "#e0e0e0",
            "--bg" to "#f5f5f7",
            "--surface" to "#ffffff",
            "--surface-alt" to "#fafafa",
            "--surface-hover" to "#f5f5f5",
            "--text" to "#222222",
            "--muted" to "#666666",
            "color-scheme" to "light",
        )
    }

    private fun declarations(vararg entries: Pair<String, String>): String =
        entries.joinToString("\n") { (name, value) -> "        $name: $value;" }
}
