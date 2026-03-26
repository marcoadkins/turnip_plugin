package com.github.turnip.util

/**
 * Converts Turnip step patterns to Cucumber-compatible regex patterns.
 *
 * Turnip uses `:placeholder` syntax (e.g., `step 'I visit :path' do |path|`)
 * while Cucumber uses regex capture groups. This converter bridges the two.
 *
 * Turnip placeholders:
 * - `:name` matches a word or quoted string: captures `(.+?)` or specific patterns
 * - Quoted strings in steps like `"some text"` are literal
 * - Turnip also supports custom placeholders defined with `placeholder :name do ... end`
 */
object TurnipPatternConverter {

    // Matches Turnip :placeholder tokens in step text
    private val PLACEHOLDER_REGEX = Regex(""":(\w+)""")

    // Matches comma-separated placeholders at the end like ", :n times"
    private val TRAILING_PLACEHOLDER_WITH_COMMA = Regex(""",\s*:(\w+)\s+(\w+)$""")

    /**
     * Convert a Turnip step pattern string to a Cucumber-compatible regex string.
     *
     * Examples:
     * - "I visit :path" -> "I visit (.+)"
     * - "I :whether_to see :text" -> "I (.+) see (.+)"
     * - "I :whether_to see the element :selector, :n times" -> "I (.+) see the element (.+), (.+) times"
     * - "I should see \"Log In\"" -> "I should see \"Log In\""
     */
    fun toRegex(turnipPattern: String): String {
        return convertPattern(turnipPattern)
    }

    /**
     * Convert a Turnip step pattern to a regex string.
     */
    private fun convertPattern(pattern: String): String {
        // Escape regex special characters except for our placeholders
        var result = escapeRegexSpecialChars(pattern)

        // Replace :placeholder patterns with capture groups
        result = PLACEHOLDER_REGEX.replace(result) { matchResult ->
            val placeholderName = matchResult.groupValues[1]
            getCaptureGroupForPlaceholder(placeholderName)
        }

        return "^$result$"
    }

    /**
     * Escape regex special chars but preserve :placeholder markers
     */
    private fun escapeRegexSpecialChars(pattern: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < pattern.length) {
            val c = pattern[i]
            when {
                c == ':' && i + 1 < pattern.length && pattern[i + 1].isLetter() -> {
                    // This is a :placeholder, don't escape
                    sb.append(c)
                }
                c in """\.[]{}()*+?|^$""" -> {
                    sb.append('\\')
                    sb.append(c)
                }
                c == '"' -> {
                    // Quoted strings in Turnip steps - keep as literal
                    sb.append("\"")
                }
                else -> {
                    sb.append(c)
                }
            }
            i++
        }
        return sb.toString()
    }

    /**
     * Returns the regex capture group pattern for a given placeholder name.
     * Standard Turnip placeholders use (.+?) for greedy-ish matching.
     */
    private fun getCaptureGroupForPlaceholder(name: String): String {
        return when (name) {
            "whether_to" -> "(should not|should|am not|am|is not|is)"
            "num", "n", "count", "number" -> "(\\d+)"
            else -> "(.+?)"
        }
    }

    /**
     * Extract placeholder names from a Turnip step pattern.
     * e.g., "I :whether_to see :text" -> ["whether_to", "text"]
     */
    fun extractPlaceholderNames(turnipPattern: String): List<String> {
        return PLACEHOLDER_REGEX.findAll(turnipPattern).map { it.groupValues[1] }.toList()
    }

    /**
     * Check if a string looks like a Turnip step pattern (contains :placeholders).
     */
    fun isTurnipPattern(text: String): Boolean {
        return PLACEHOLDER_REGEX.containsMatchIn(text)
    }

    /**
     * Convert a Turnip step pattern to a human-readable completion suggestion.
     * Replaces :placeholder with <placeholder> for display.
     */
    fun toCompletionText(turnipPattern: String): String {
        return PLACEHOLDER_REGEX.replace(turnipPattern) { matchResult ->
            "<${matchResult.groupValues[1]}>"
        }
    }
}

