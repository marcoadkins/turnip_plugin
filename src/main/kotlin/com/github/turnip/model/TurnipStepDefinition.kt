package com.github.turnip.model

import com.github.turnip.util.TurnipPatternConverter
import com.intellij.psi.PsiElement
import org.jetbrains.plugins.cucumber.steps.AbstractStepDefinition

/**
 * Represents a single Turnip step definition, wrapping the PSI element
 * (the `step 'pattern' do` call) and providing the Cucumber-compatible regex.
 *
 * This class bridges between the Turnip `step 'I visit :path' do` syntax
 * and the Cucumber plugin's regex-based step matching system.
 */
class TurnipStepDefinition(
    element: PsiElement,
    private val turnipPattern: String
) : AbstractStepDefinition(element) {

    override fun getVariableNames(): List<String> {
        return TurnipPatternConverter.extractPlaceholderNames(turnipPattern)
    }

    override fun getCucumberRegexFromElement(element: PsiElement?): String? {
        return TurnipPatternConverter.toRegex(turnipPattern)
    }

    /**
     * Get the original Turnip pattern string.
     */
    fun getTurnipPattern(): String = turnipPattern
}

