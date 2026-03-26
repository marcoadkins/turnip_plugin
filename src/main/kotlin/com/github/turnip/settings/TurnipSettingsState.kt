package com.github.turnip.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.project.Project

@Service(Service.Level.PROJECT)
@State(
    name = "TurnipSettingsState",
    storages = [Storage("turnip-support.xml")]
)
class TurnipSettingsState : PersistentStateComponent<TurnipSettingsState.State> {

    data class State(
        var stepDefinitionPaths: String = "spec/steps",
        var featurePaths: String = "spec/acceptance",
        var stepFilePattern: String = "*_steps.rb",
        var additionalStepPatterns: String = "placeholders.rb"
    )

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        myState = state
    }

    val stepDefinitionPaths: List<String>
        get() = myState.stepDefinitionPaths.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val featurePaths: List<String>
        get() = myState.featurePaths.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val stepFilePatterns: List<String>
        get() {
            val patterns = mutableListOf<String>()
            patterns.addAll(myState.stepFilePattern.split(",").map { it.trim() }.filter { it.isNotEmpty() })
            patterns.addAll(myState.additionalStepPatterns.split(",").map { it.trim() }.filter { it.isNotEmpty() })
            return patterns
        }

    companion object {
        fun getInstance(project: Project): TurnipSettingsState {
            return project.getService(TurnipSettingsState::class.java)
        }
    }
}

