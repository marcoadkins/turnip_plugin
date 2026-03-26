package com.github.turnip.settings

import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import javax.swing.JComponent
import javax.swing.JPanel

class TurnipSettingsPanel {
    private val stepDefinitionPathsField = JBTextField()
    private val featurePathsField = JBTextField()
    private val stepFilePatternField = JBTextField()
    private val additionalStepPatternsField = JBTextField()

    val panel: JPanel = FormBuilder.createFormBuilder()
        .addLabeledComponent(JBLabel("Step definition paths (comma-separated):"), stepDefinitionPathsField, 1, false)
        .addLabeledComponent(JBLabel("Feature file paths (comma-separated):"), featurePathsField, 1, false)
        .addLabeledComponent(JBLabel("Step file patterns (comma-separated):"), stepFilePatternField, 1, false)
        .addLabeledComponent(JBLabel("Additional step file patterns:"), additionalStepPatternsField, 1, false)
        .addComponentFillVertically(JPanel(), 0)
        .panel

    val preferredFocusedComponent: JComponent
        get() = stepDefinitionPathsField

    var stepDefinitionPaths: String
        get() = stepDefinitionPathsField.text
        set(value) { stepDefinitionPathsField.text = value }

    var featurePaths: String
        get() = featurePathsField.text
        set(value) { featurePathsField.text = value }

    var stepFilePattern: String
        get() = stepFilePatternField.text
        set(value) { stepFilePatternField.text = value }

    var additionalStepPatterns: String
        get() = additionalStepPatternsField.text
        set(value) { additionalStepPatternsField.text = value }
}

