package com.example.translationpractice

/**
 * 网页端独立主题：不跟随手机主题，由网页自行选择并保存在浏览器本地。
 */
object WebTheme {

    const val PLACEHOLDER = "/*__THEME_VARS__*/"

    fun css(): String = """
:root {
    --primary: #6200ee;
    --primary-dark: #4a00b0;
    --primary-soft: rgba(98, 0, 238, 0.25);
    --on-primary: #ffffff;
    --danger: #d32f2f;
    --danger-border: #f0c4c4;
    --danger-bg: #fdecec;
    --success: #2e7d32;
    --border: #e0e0e0;
    --bg: #f5f5f7;
    --surface: #ffffff;
    --surface-alt: #fafafa;
    --surface-hover: #f5f5f5;
    --text: #222222;
    --muted: #666666;
    color-scheme: light;
}
:root[data-theme="dark"] {
    --primary: #bb86fc;
    --primary-dark: #9a6ae6;
    --primary-soft: rgba(187, 134, 252, 0.3);
    --on-primary: #000000;
    --danger: #ff6b6b;
    --danger-border: #6b3a3a;
    --danger-bg: rgba(255, 107, 107, 0.15);
    --success: #66bb6a;
    --border: #5c5c66;
    --bg: #121212;
    --surface: #1e1e1e;
    --surface-alt: #252525;
    --surface-hover: #2b2b2b;
    --text: #e6e1e5;
    --muted: #b0aeb3;
    color-scheme: dark;
}
:root[data-theme="mori_soft"] {
    --primary: #2f7d4a;
    --primary-dark: #24633a;
    --primary-soft: rgba(47, 125, 74, 0.25);
    --on-primary: #ffffff;
    --danger: #b3261e;
    --danger-border: #e0b4b0;
    --danger-bg: #f7e5e3;
    --success: #2f7d4a;
    --border: #b5d7bc;
    --bg: #e2f2e5;
    --surface: #fbfefb;
    --surface-alt: #f1f8f2;
    --surface-hover: #eef6ef;
    --text: #12220f;
    --muted: #334d38;
    color-scheme: light;
}
:root[data-theme="mori_forest"] {
    --primary: #2f7d4a;
    --primary-dark: #143a1f;
    --primary-soft: rgba(47, 125, 74, 0.25);
    --on-primary: #ffffff;
    --danger: #b3261e;
    --danger-border: #8f5c58;
    --danger-bg: rgba(179, 38, 30, 0.14);
    --success: #1f5e2b;
    --border: #74a37d;
    --bg: #a9d2ae;
    --surface: #c8e4cc;
    --surface-alt: #b7d9bb;
    --surface-hover: #b0d5b5;
    --text: #0e1e10;
    --muted: #2b4632;
    color-scheme: light;
}
    """.trimIndent()
}
