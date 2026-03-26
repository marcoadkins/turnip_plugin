package com.github.turnip

import com.github.turnip.util.TurnipPatternConverter
import org.junit.Assert.*
import org.junit.Test

class TurnipPatternConverterTest {

    @Test
    fun `converts simple pattern without placeholders`() {
        val result = TurnipPatternConverter.toRegex("I visit the homepage")
        assertEquals("^I visit the homepage$", result)
    }

    @Test
    fun `converts pattern with single placeholder`() {
        val result = TurnipPatternConverter.toRegex("I visit :path")
        assertEquals("^I visit (.+?)$", result)
    }

    @Test
    fun `converts pattern with multiple placeholders`() {
        val result = TurnipPatternConverter.toRegex("I click the :text link within :element_id")
        assertEquals("^I click the (.+?) link within (.+?)$", result)
    }

    @Test
    fun `converts whether_to placeholder to alternation`() {
        val result = TurnipPatternConverter.toRegex("I :whether_to see :text")
        assertEquals("^I (should not|should|am not|am|is not|is) see (.+?)$", result)
    }

    @Test
    fun `converts num placeholder to digit pattern`() {
        val result = TurnipPatternConverter.toRegex("I wait :num seconds")
        assertEquals("^I wait (\\d+) seconds$", result)
    }

    @Test
    fun `converts n placeholder to digit pattern`() {
        val result = TurnipPatternConverter.toRegex("I :whether_to see the element :selector, :n times")
        assertEquals("^I (should not|should|am not|am|is not|is) see the element (.+?), (\\d+) times$", result)
    }

    @Test
    fun `extracts placeholder names`() {
        val names = TurnipPatternConverter.extractPlaceholderNames("I :whether_to see :text within :selector")
        assertEquals(listOf("whether_to", "text", "selector"), names)
    }

    @Test
    fun `extracts no placeholder names from plain text`() {
        val names = TurnipPatternConverter.extractPlaceholderNames("I visit the homepage")
        assertEquals(emptyList<String>(), names)
    }

    @Test
    fun `detects turnip pattern`() {
        assertTrue(TurnipPatternConverter.isTurnipPattern("I visit :path"))
        assertFalse(TurnipPatternConverter.isTurnipPattern("I visit the homepage"))
    }

    @Test
    fun `generates completion text`() {
        val text = TurnipPatternConverter.toCompletionText("I :whether_to see :text")
        assertEquals("I <whether_to> see <text>", text)
    }

    @Test
    fun `handles pattern with quoted strings`() {
        val result = TurnipPatternConverter.toRegex("I should see \"Log In\"")
        assertEquals("^I should see \"Log In\"$", result)
    }

    @Test
    fun `escapes regex special characters in literal text`() {
        val result = TurnipPatternConverter.toRegex("I see the element .ez-modal.is-active")
        assertEquals("^I see the element \\.ez\\-modal\\.is\\-active$", result)
    }

    @Test
    fun `handles complex pattern with underscore placeholder`() {
        val result = TurnipPatternConverter.toRegex("I :whether_to see that the :field_name field has errors")
        assertEquals("^I (should not|should|am not|am|is not|is) see that the (.+?) field has errors$", result)
    }

    @Test
    fun `handles pattern starting with placeholder`() {
        val result = TurnipPatternConverter.toRegex(":name cookie should be nil")
        assertEquals("^(.+?) cookie should be nil$", result)
    }

    @Test
    fun `handles multiple colon-prefixed placeholders adjacent`() {
        val result = TurnipPatternConverter.toRegex("I login with username: :username and password: :password")
        // The colon before the space in "username: :username" - "username:" is literal, ":username" is a placeholder
        assertTrue(result.contains("(.+?)"))
    }
}

