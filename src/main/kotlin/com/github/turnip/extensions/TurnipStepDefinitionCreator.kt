package com.github.turnip.extensions

import com.intellij.openapi.project.guessProjectDir
import com.intellij.psi.PsiDirectory
import com.intellij.psi.PsiFile
import org.jetbrains.plugins.cucumber.AbstractStepDefinitionCreator
import org.jetbrains.plugins.cucumber.psi.GherkinStep

/**
 * Creates new Turnip step definitions when the user invokes the "Create step definition"
 * quick fix from an undefined step in a .feature file.
 *
 * Generates code like:
 * ```ruby
 * step 'I do something with :param' do |param|
 *   pending 'step implementation'
 * end
 * ```
 */
class TurnipStepDefinitionCreator : AbstractStepDefinitionCreator() {

    override fun createStepDefinitionContainer(dir: PsiDirectory, name: String): PsiFile {
        // Create a new step file in the target directory
        val fileName = if (name.endsWith(".rb")) name else "${name}_steps.rb"
        val existingFile = dir.findFile(fileName)
        if (existingFile != null) {
            return existingFile
        }

        return dir.createFile(fileName)
    }

    override fun createStepDefinition(step: GherkinStep, file: PsiFile, withTemplate: Boolean): Boolean {
        val stepText = step.name ?: return false
        val project = file.project

        // Generate the Turnip step definition code
        val stepCode = generateStepDefinition(stepText)

        // Add the step definition to the file
        val document = com.intellij.openapi.fileEditor.FileDocumentManager.getInstance()
            .getDocument(file.virtualFile) ?: return false

        com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction(project) {
            val text = document.text
            val insertionPoint = findInsertionPoint(text)
            document.insertString(insertionPoint, "\n$stepCode\n")
        }

        return true
    }

    override fun getDefaultStepFileName(step: GherkinStep): String {
        return "new_steps.rb"
    }

    override fun getDefaultStepDefinitionFolderPath(step: GherkinStep): String {
        val featureFile = step.containingFile
        val project = featureFile.project
        val settings = com.github.turnip.settings.TurnipSettingsState.getInstance(project)
        val baseDir = project.guessProjectDir()?.path ?: ""
        val stepPath = settings.stepDefinitionPaths.firstOrNull() ?: "spec/steps"
        return "$baseDir/$stepPath"
    }

    /**
     * Generate a Turnip step definition from a Gherkin step text.
     *
     * Analyzes the step text to detect which parts should become :placeholder params
     * and which parts are literal text.
     */
    private fun generateStepDefinition(stepText: String): String {
        // Detect quoted strings and convert them to :placeholders
        val placeholders = mutableListOf<String>()
        var pattern = stepText

        // Replace quoted strings with placeholders
        val quotedPattern = Regex(""""([^"]+)"""")
        var paramIndex = 0
        pattern = quotedPattern.replace(pattern) { matchResult ->
            val paramName = "param${++paramIndex}"
            placeholders.add(paramName)
            ":$paramName"
        }

        // Build the block parameters
        val blockParams = if (placeholders.isNotEmpty()) {
            " |${placeholders.joinToString(", ")}|"
        } else {
            ""
        }

        return """  step '$pattern' do$blockParams
    pending 'step implementation'
  end"""
    }

    /**
     * Find the best insertion point in the file for a new step definition.
     * Tries to insert before the last `end` (closing a module) or at end of file.
     */
    private fun findInsertionPoint(text: String): Int {
        // Find the last 'end' keyword that closes a module
        val lastEnd = text.lastIndexOf("\nend")
        if (lastEnd >= 0) {
            return lastEnd
        }

        // Otherwise, insert at end of file
        return text.length
    }
}





