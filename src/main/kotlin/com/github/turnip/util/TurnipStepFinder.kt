package com.github.turnip.util

import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.plugins.ruby.ruby.lang.psi.methodCall.RCall

/**
 * Finds Turnip step definitions in Ruby files by scanning for `step 'pattern' do ... end` calls.
 *
 * Turnip step definitions look like:
 * ```ruby
 * step 'I visit :path' do |path|
 *   visit path
 * end
 * ```
 *
 * They may be inside a module:
 * ```ruby
 * module BrowserSteps
 *   step 'I visit :path' do |path|
 *     visit path
 *   end
 * end
 * ```
 *
 * Or at top level. Steps can also be string concatenations:
 * ```ruby
 * step 'I login in an alternate session with username: :username and password: :password ' \
 *      'then I should see the teams nag banner' do |username, password|
 * ```
 */
object TurnipStepFinder {

    /**
     * Data class representing a found Turnip step definition.
     */
    data class FoundStep(
        val pattern: String,
        val element: PsiElement,
        val file: PsiFile
    )

    /**
     * Find all Turnip step definitions in a given PsiFile.
     */
    fun findStepsInFile(psiFile: PsiFile): List<FoundStep> {
        val steps = mutableListOf<FoundStep>()

        // Find all method calls named "step" in the file
        val calls = PsiTreeUtil.findChildrenOfType(psiFile, RCall::class.java)

        for (call in calls) {
            val stepPattern = extractStepPattern(call)
            if (stepPattern != null) {
                steps.add(FoundStep(stepPattern, call, psiFile))
            }
        }

        return steps
    }

    /**
     * Extract the step pattern string from a Turnip `step 'pattern' do ... end` call.
     * Returns null if this is not a valid step definition call.
     *
     * IMPORTANT: Only matches step *definitions* (with a `do...end` block), not nested
     * step *invocations* (without a block). For example:
     * - `step 'I visit :path' do |path| ... end`  -> returns "I visit :path" (definition)
     * - `step 'I visit "/login"'`                  -> returns null (invocation, not a definition)
     */
    fun extractStepPattern(call: RCall): String? {
        // Check that the method name is "step"
        // RCall.command returns the command name for method calls like `step 'text' do`
        // RCall.name may also return it; try both
        val methodName = call.command ?: call.name
        if (methodName == null) {
            // Fallback: check if the call text starts with "step "
            val callText = call.text ?: return null
            if (!callText.trimStart().startsWith("step ") && !callText.trimStart().startsWith("step(")) {
                return null
            }
        } else if (methodName != "step") {
            return null
        }

        // Only match step *definitions* (with a do...end block), not nested step
        // *invocations* (without a block). This prevents navigating to a step call
        // inside another step's body instead of the actual step definition.
        if (!hasBlock(call)) {
            return null
        }

        // Get the arguments
        val args = call.arguments
        if (args.isEmpty()) return null

        val firstArg = args[0]
        return extractStringValue(firstArg)
    }

    /**
     * Check if an RCall has an associated do...end block, indicating it is a step
     * definition rather than a step invocation.
     *
     * A step definition looks like:
     *   step 'pattern' do |args| ... end
     * A step invocation (nested call) looks like:
     *   step 'I visit "/login"'
     *
     * In the Ruby PSI, a `step 'x' do ... end` block call may be represented in
     * several ways depending on the parser version:
     * 1. The RCall itself contains block-related child nodes.
     * 2. The RCall's parent is a block/iterator node that wraps the call + block.
     * 3. Fall back to text-based detection of the `do` keyword.
     */
    private fun hasBlock(call: RCall): Boolean {
        // Strategy 1: Check PSI children for a block body node.
        val children = call.children
        for (child in children) {
            val childClass = child.javaClass.name
            if (childClass.contains("CompoundStatement") ||
                childClass.contains("BodyStatement") ||
                childClass.contains("CodeBlock") ||
                childClass.contains("DoBlock") ||
                childClass.contains("BlockCall") ||
                childClass.contains("Block") ||
                childClass.contains("Iterator")) {
                return true
            }
        }

        // Strategy 2: Check the parent node. In many Ruby PSI implementations,
        // `step 'x' do ... end` is an iterator/block-call where the RCall is a
        // child of the block node, not the other way around.
        val parent = call.parent
        if (parent != null) {
            val parentClass = parent.javaClass.name
            if (parentClass.contains("BlockCall") ||
                parentClass.contains("DoBlock") ||
                parentClass.contains("Iterator") ||
                parentClass.contains("CodeBlock")) {
                return true
            }
        }

        // Strategy 3: Check the call text for a do...end or { } block pattern.
        val callText = call.text ?: return false
        if (callText.contains(Regex("""\bdo\b(\s*\|[^|]*\|)?\s*"""))) {
            return true
        }

        // Strategy 4: Check next sibling in the PSI tree. The Ruby parser may split
        // `step 'x' do ... end` into the RCall and a sibling block node.
        var nextSibling = call.nextSibling
        while (nextSibling != null) {
            val sibClass = nextSibling.javaClass.name
            if (sibClass.contains("Block") || sibClass.contains("Iterator") ||
                sibClass.contains("DoBlock") || sibClass.contains("CodeBlock")) {
                return true
            }
            // Skip whitespace/newline nodes
            val sibText = nextSibling.text?.trim() ?: ""
            if (sibText.isNotEmpty()) break
            nextSibling = nextSibling.nextSibling
        }

        // Strategy 5: Check if the parent text has a `do` keyword appearing right
        // after this call's text, suggesting this call is followed by a block.
        val parentText = parent?.text
        if (parentText != null && callText.isNotEmpty()) {
            val idx = parentText.indexOf(callText)
            if (idx >= 0) {
                val afterCall = parentText.substring(idx + callText.length).trimStart()
                if (afterCall.startsWith("do") &&
                    (afterCall.length == 2 || !afterCall[2].isLetterOrDigit())) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * Extract a string value from a PSI element, handling:
     * - Simple string literals: 'text' or "text"
     * - String concatenations: 'part1' \n 'part2'
     */
    private fun extractStringValue(element: PsiElement): String? {
        val text = element.text ?: return null

        // Handle simple string literals
        if ((text.startsWith("'") && text.endsWith("'")) ||
            (text.startsWith("\"") && text.endsWith("\""))) {
            return text.substring(1, text.length - 1)
        }

        // For more complex expressions, try to get the text content
        // This handles string concatenation and other patterns
        return tryExtractConcatenatedString(element)
    }

    /**
     * Try to extract a concatenated string value from a compound expression.
     */
    private fun tryExtractConcatenatedString(element: PsiElement): String? {
        val text = element.text ?: return null

        // Try to handle Ruby string concatenation ('a' 'b' or 'a' \ \n 'b')
        val stringLiteralPattern = Regex("""['"]([^'"]*?)['"]""")
        val matches = stringLiteralPattern.findAll(text)
        val parts = matches.map { it.groupValues[1] }.toList()

        return if (parts.isNotEmpty()) {
            parts.joinToString("")
        } else {
            null
        }
    }

    /**
     * Check if a file is likely a Turnip step definition file.
     */
    fun isStepDefinitionFile(file: VirtualFile, project: Project): Boolean {
        if (!file.name.endsWith(".rb")) return false

        val settings = com.github.turnip.settings.TurnipSettingsState.getInstance(project)
        val path = file.path

        // Check if the file matches any configured step file patterns
        for (stepPath in settings.stepDefinitionPaths) {
            if (path.contains("/$stepPath/") || path.contains("\\$stepPath\\")) {
                return true
            }
        }

        // Also check by filename pattern
        val fileName = file.name
        for (pattern in settings.stepFilePatterns) {
            if (matchesGlob(fileName, pattern)) {
                return true
            }
        }

        // Fallback: check if file contains 'step' method calls
        // This is more expensive but catches edge cases
        return false
    }

    /**
     * Simple glob matching for file name patterns.
     */
    private fun matchesGlob(fileName: String, pattern: String): Boolean {
        val regex = pattern
            .replace(".", "\\.")
            .replace("*", ".*")
            .replace("?", ".")
        return Regex(regex).matches(fileName)
    }

    /**
     * Find all Ruby files that could contain step definitions in the project.
     */
    fun findStepDefinitionFiles(project: Project): List<VirtualFile> {
        val result = mutableListOf<VirtualFile>()
        val baseDir = project.guessProjectDir() ?: return result
        val settings = com.github.turnip.settings.TurnipSettingsState.getInstance(project)

        for (stepPath in settings.stepDefinitionPaths) {
            val dir = baseDir.findFileByRelativePath(stepPath)
            if (dir != null && dir.isDirectory) {
                collectRubyFiles(dir, result)
            }
        }

        return result
    }

    /**
     * Recursively collect all .rb files from a directory.
     */
    private fun collectRubyFiles(dir: VirtualFile, result: MutableList<VirtualFile>) {
        for (child in dir.children) {
            if (child.isDirectory) {
                collectRubyFiles(child, result)
            } else if (child.name.endsWith(".rb")) {
                result.add(child)
            }
        }
    }

    /**
     * Find all step definitions across the entire project.
     */
    fun findAllSteps(project: Project): List<FoundStep> {
        val allSteps = mutableListOf<FoundStep>()
        val psiManager = PsiManager.getInstance(project)

        val stepFiles = findStepDefinitionFiles(project)
        for (vFile in stepFiles) {
            val psiFile = psiManager.findFile(vFile) ?: continue
            allSteps.addAll(findStepsInFile(psiFile))
        }

        return allSteps
    }
}





