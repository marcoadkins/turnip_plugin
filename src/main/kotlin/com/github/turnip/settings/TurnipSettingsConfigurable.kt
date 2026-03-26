package com.github.turnip.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import javax.swing.JComponent

class TurnipSettingsConfigurable(private val project: Project) : Configurable {
    private var settingsPanel: TurnipSettingsPanel? = null

    override fun getDisplayName(): String = "Turnip Support"

    override fun getPreferredFocusedComponent(): JComponent? {
        return settingsPanel?.preferredFocusedComponent
    }

    override fun createComponent(): JComponent? {
        settingsPanel = TurnipSettingsPanel()
        return settingsPanel?.panel
    }

    override fun isModified(): Boolean {
        val settings = TurnipSettingsState.getInstance(project)
        val state = settings.state
        val panel = settingsPanel ?: return false
        return panel.stepDefinitionPaths != state.stepDefinitionPaths ||
                panel.featurePaths != state.featurePaths ||
                panel.stepFilePattern != state.stepFilePattern ||
                panel.additionalStepPatterns != state.additionalStepPatterns
    }

    override fun apply() {
        val settings = TurnipSettingsState.getInstance(project)
        val state = settings.state
        val panel = settingsPanel ?: return
        state.stepDefinitionPaths = panel.stepDefinitionPaths
        state.featurePaths = panel.featurePaths
        state.stepFilePattern = panel.stepFilePattern
        state.additionalStepPatterns = panel.additionalStepPatterns
    }

    override fun reset() {
        val settings = TurnipSettingsState.getInstance(project)
        val state = settings.state
        val panel = settingsPanel ?: return
        panel.stepDefinitionPaths = state.stepDefinitionPaths
        panel.featurePaths = state.featurePaths
        panel.stepFilePattern = state.stepFilePattern
        panel.additionalStepPatterns = state.additionalStepPatterns
    }

    override fun disposeUIResources() {
        settingsPanel = null
    }
}

