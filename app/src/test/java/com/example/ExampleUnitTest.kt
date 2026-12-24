package com.example

import com.example.util.ArabicAndMathSymbols
import com.example.util.GitHubUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testArabicNumeralConversion() {
        val english = "Math 2026: x = 15 + 7 = 22"
        val arabic = ArabicAndMathSymbols.toArabicNumerals(english)
        assertEquals("Math ٢٠٢٦: x = ١٥ + ٧ = ٢٢", arabic)

        val reverted = ArabicAndMathSymbols.toEnglishNumerals(arabic)
        assertEquals(english, reverted)
    }

    @Test
    fun testGitHubVersionComparison() {
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("0.9.5", "1.0.0"))
    }

    @Test
    fun testOnlySingleOfficialTemplateExists() {
        assertEquals(1, com.example.data.template.TemplateProvider.templates.size)
        assertEquals("official_iraqi_exam", com.example.data.template.TemplateProvider.templates.first().id)
        assertEquals("88hussein66-oss/com.hussein_abu_edward", com.example.data.repository.DEFAULT_GITHUB_REPO)
    }
}
