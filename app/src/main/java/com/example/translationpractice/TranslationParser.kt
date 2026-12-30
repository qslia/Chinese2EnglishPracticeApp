package com.example.translationpractice

data class Translation(
    val chinese: String,
    val english: String,
    val id: Long = 0L,
    val importDate: String? = null,
    val lastViewedDate: String? = null,
)

data class ParseResult(
    val entries: List<Translation>,
    val errors: List<String>,
)

/**
 * 解析“中文|英文”格式的文本。
 *
 * 每行一条，空行会被忽略；任何格式错误的行都会记录到 [ParseResult.errors]，
 * 此时应拒绝整批导入，让用户先修正文本。
 */
object TranslationParser {
    private const val SEPARATOR = '|'

    fun parse(text: String): ParseResult {
        val entries = mutableListOf<Translation>()
        val errors = mutableListOf<String>()

        text.lines().forEachIndexed { index, rawLine ->
            val lineNumber = index + 1
            val line = rawLine.trim()
            if (line.isEmpty()) {
                return@forEachIndexed
            }

            val separatorCount = line.count { it == SEPARATOR }
            if (separatorCount == 0) {
                errors += "第${lineNumber}行：缺少分隔符 |"
                return@forEachIndexed
            }
            if (separatorCount > 1) {
                errors += "第${lineNumber}行：只能包含一个分隔符 |"
                return@forEachIndexed
            }

            val parts = line.split(SEPARATOR, limit = 2)
            val chinese = parts[0].trim()
            val english = parts[1].trim()
            when {
                chinese.isEmpty() -> errors += "第${lineNumber}行：中文不能为空"
                english.isEmpty() -> errors += "第${lineNumber}行：英文不能为空"
                else -> entries += Translation(chinese, english)
            }
        }

        return ParseResult(entries, errors)
    }

    /**
     * 导出为可再次导入的文本：每行一条“中文|英文”，按传入顺序输出。
     */
    fun formatForExport(entries: List<Translation>): String {
        if (entries.isEmpty()) {
            return ""
        }
        return entries.joinToString(separator = "\n", postfix = "\n") {
            "${it.chinese}|${it.english}"
        }
    }
}
