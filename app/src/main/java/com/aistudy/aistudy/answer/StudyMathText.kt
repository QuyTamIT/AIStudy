package com.aistudy.aistudy.answer

/** Presentation only; stored answers and grading values remain unchanged. */
internal object StudyMathText {
    private val inlineCode = Regex("(?<!`)(`+)(?!`)(.*?)\\1(?!`)", RegexOption.DOT_MATCHES_ALL)
    private val unclosedFence = Regex("(?m)^ {0,3}(?:`{3,}|~{3,}).*$")
    private val math = Regex("""\$\$(.+?)\$\$|(?<![\\$])\$([^$\n]+)\$|\\\((.+?)\\\)|\\\[(.+?)\\\]""", RegexOption.DOT_MATCHES_ALL)
    private val fraction = Regex("""\\frac\s*\{([^{}]+)\}\s*\{([^{}]+)\}""")
    private val command = Regex("""\\[a-zA-Z]+""")
    private val words = Regex("""\p{L}{2,}""")
    private val exponent = Regex(
        """((?<![\p{L}\p{N}\\^])[\p{L}\p{N}]+|[)\]}])\^(?:\{([+-]?[0-9]+)\}|([+-]?[0-9]+))(?![\p{L}\p{N}^]|\.[0-9])"""
    )
    private const val EXPONENT_CHARACTERS = "0123456789+-"
    private const val SUPERSCRIPT_CHARACTERS = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻"
    private val symbols = mapOf(
        "\\implies" to "⇒", "\\Rightarrow" to "⇒", "\\times" to "×",
        "\\cdot" to "·", "\\div" to "÷", "\\pm" to "±",
        "\\neq" to "≠", "\\leq" to "≤", "\\geq" to "≥"
    )

    fun format(source: String): String = AnswerTextBlocks.split(source).joinToString("") { block ->
        if (block.isCode) block.text else {
            // An unfinished code fence must also keep its literal contents.
            val fenceStart = unclosedFence.find(block.text)?.range?.first ?: block.text.length
            val prose = block.text.substring(0, fenceStart)
            buildString {
                var start = 0
                for (code in inlineCode.findAll(prose)) {
                    append(formatProse(prose.substring(start, code.range.first)))
                    append(code.value)
                    start = code.range.last + 1
                }
                append(formatProse(prose.substring(start)))
                append(block.text.substring(fenceStart))
            }
        }
    }

    private fun formatProse(source: String): String = buildString {
        var start = 0
        for (match in math.findAll(source)) {
            val before = source.substring(start, match.range.first)
            append(readableExpression(before) ?: before)
            val expression = match.groupValues.drop(1).first { it.isNotEmpty() }
            // Currency such as "$5 and $10" is prose, not a math delimiter pair.
            val nextIsAmount = match.groups[2] != null &&
                source.getOrNull(match.range.last + 1)?.isDigit() == true
            val looksLikeCurrencyProse = match.groups[2] != null &&
                words.containsMatchIn(command.replace(expression, ""))
            append(if (nextIsAmount || looksLikeCurrencyProse) match.value
                else readableExpression(expression) ?: match.value)
            start = match.range.last + 1
        }
        val tail = source.substring(start)
        append(readableExpression(tail) ?: tail)
    }

    private fun readableExpression(source: String): String? {
        var text = source
        // Support the legacy fractions seen in saved answers, preserving grouping.
        for (depth in 0 until 16) {
            val next = fraction.replace(text) { "(${it.groupValues[1]})/(${it.groupValues[2]})" }
            if (next == text) break
            text = next
        }
        text = command.replace(text) { symbols[it.value] ?: it.value }
        // Unsupported LaTeX stays intact rather than silently losing notation.
        if (command.containsMatchIn(text)) return null
        return exponent.replace(text) { match ->
            val power = match.groupValues[2].ifEmpty { match.groupValues[3] }
            buildString {
                append(match.groupValues[1])
                for (digitOrSign in power) {
                    append(SUPERSCRIPT_CHARACTERS[EXPONENT_CHARACTERS.indexOf(digitOrSign)])
                }
            }
        }
    }
}
