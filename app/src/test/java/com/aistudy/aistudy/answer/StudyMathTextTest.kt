package com.aistudy.aistudy.answer

import org.junit.Assert.assertEquals
import org.junit.Test

class StudyMathTextTest {
    @Test fun powersRenderInsideFinalAnswerProse() {
        assertEquals(
            "The solutions to the equation x² - 5x + 6 = 0 are x = 2 and x = 3.",
            StudyMathText.format("The solutions to the equation x^2 - 5x + 6 = 0 are x = 2 and x = 3.")
        )
    }

    @Test fun powersSupportSignedIntegersAndGrouping() {
        assertEquals("(x + 1)¹⁰ = 10⁻³ · y⁺²", StudyMathText.format(
            """\((x + 1)^{10} = 10^-3 \cdot y^{+2}\)"""
        ))
        assertEquals("x^2.5, x^2^3, x^{n+1}, x², `x^2`",
            StudyMathText.format("x^2.5, x^2^3, x^{n+1}, x², `x^2`"))
    }

    @Test fun unsupportedDelimitedFormulaDoesNotPreventOtherMathFromRendering() {
        val unsupported = """\(\unknown{x^2}\)"""
        assertEquals("$unsupported and x² and sin(x)²",
            StudyMathText.format("""$unsupported and x^2 and \(sin(x)^2\)"""))
    }

    @Test fun legacyExpressionsBecomeReadableWithoutChangingGrouping() {
        assertEquals("x = (21)/(3) ⇒ x = 7", StudyMathText.format("""x = \frac{21}{3} \implies x = 7"""))
        assertEquals("(a + b)/(c - d)", StudyMathText.format("""\frac{a + b}{c - d}"""))
    }

    @Test fun inlineAndDisplayMathKeepVietnameseAndRealNewlines() {
        assertEquals("Nghiệm là x = 7.\n2 × 3 = 6", StudyMathText.format("Nghiệm là \$x = 7\$.\n\$\$2 \\times 3 = 6\$\$"))
        assertEquals("x = 6", StudyMathText.format("""\(x = 6\)"""))
    }

    @Test fun nestedFractionsPreservePrecedence() {
        assertEquals("((a)/(b))/(c)", StudyMathText.format("""\frac{\frac{a}{b}}{c}"""))
    }

    @Test fun codeIsPreservedVerbatim() {
        val source = """
            Nghiệm ${'$'}x = 7${'$'}.
            ```python
            formula = r"\frac{21}{3}"
            price = "${'$'}5"
            ```
            Inline `\implies` và `${'$'}x${'$'}` giữ nguyên.
        """.trimIndent()
        assertEquals(source.replace("Nghiệm ${'$'}x = 7${'$'}.", "Nghiệm x = 7."), StudyMathText.format(source))
    }

    @Test fun ordinaryCurrencyAndPathsStayUnchanged() {
        for (source in listOf("Price ${'$'}5 and ${'$'}10", "Giá ${'$'}5 và ${'$'}10", "${'$'}5–${'$'}10", "Budget ${'$'}100", """C:\notes\new.txt""", "Text in Vietnamese: tiếng Việt.")) {
            assertEquals(source, StudyMathText.format(source))
        }
    }

    @Test fun doubleBacktickCodeMayContainSingleBackticks() {
        val source = "Giữ `` `\\implies` `` nguyên."
        assertEquals(source, StudyMathText.format(source))
    }

    @Test fun malformedOrUnsupportedMathIsNotSilentlyDiscarded() {
        for (source in listOf("""\frac{21}""", """${'$'}\unknown{x}${'$'}""", """${'$'}\begin{matrix}1&2\end{matrix}${'$'}""")) {
            assertEquals(source, StudyMathText.format(source))
        }
    }
}
