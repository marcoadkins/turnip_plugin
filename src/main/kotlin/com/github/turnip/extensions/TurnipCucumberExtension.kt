package com.github.turnip.extensions

import com.github.turnip.model.TurnipStepDefinition
import com.github.turnip.util.TurnipStepFinder
import com.intellij.openapi.module.Module
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import org.jetbrains.plugins.cucumber.BDDFrameworkType
import org.jetbrains.plugins.cucumber.StepDefinitionCreator
import org.jetbrains.plugins.cucumber.psi.GherkinFile
import org.jetbrains.plugins.cucumber.steps.AbstractCucumberExtension
import org.jetbrains.plugins.cucumber.steps.AbstractStepDefinition

/**
 * Main extension point implementation that integrates Turnip step definitions
 * with the IntelliJ Cucumber/Gherkin plugin infrastructure.
 *
 * This enables:
 * - CMD-click from Gherkin step text to Turnip step definitions
 * - Autocomplete/intellisense for step text in .feature files
 * - "Undefined step" inspections
 * - "Create step definition" quick fixes
 */
class TurnipCucumberExtension : AbstractCucumberExtension() {

    override fun isStepLikeFile(child: PsiElement, parent: PsiElement): Boolean {
        val file = child.containingFile ?: return false
        val virtualFile = file.virtualFile ?: return false
        if (!virtualFile.name.endsWith(".rb")) return false

        val project = child.project
        return TurnipStepFinder.isStepDefinitionFile(virtualFile, project)
    }

    override fun isWritableStepLikeFile(child: PsiElement, parent: PsiElement): Boolean {
        return isStepLikeFile(child, parent)
    }

    override fun getStepDefinitionContainers(featureFile: GherkinFile): Collection<PsiFile> {
        val project = featureFile.project
        val stepFiles = TurnipStepFinder.findStepDefinitionFiles(project)
        val psiManager = PsiManager.getInstance(project)
        return stepFiles.mapNotNull { psiManager.findFile(it) }
    }

    override fun loadStepsFor(featureFile: PsiFile?, module: Module): List<AbstractStepDefinition> {
        val project = module.project
        val foundSteps = TurnipStepFinder.findAllSteps(project)

        return foundSteps.map { step ->
            TurnipStepDefinition(step.element, step.pattern)
        }
    }

    override fun getStepDefinitionCreator(): StepDefinitionCreator {
        return TurnipStepDefinitionCreator()
    }

    override fun getStepFileType(): BDDFrameworkType {
        return BDDFrameworkType(
            org.jetbrains.plugins.ruby.ruby.lang.RubyFileType.RUBY,
            "Turnip"
        )
    }

}



