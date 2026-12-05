package com.haru.math.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haru.math.domain.curriculum.CurriculumNode
import com.haru.math.domain.curriculum.CurriculumRepository
import com.haru.math.domain.curriculum.CurriculumUnit
import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.curriculum.NodeType
import com.haru.math.domain.model.TopicMastery
import com.haru.math.domain.progress.ProgressRepository
import com.haru.math.domain.progress.TopicKeys
import com.haru.math.domain.repository.TopicMasteryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class MapUiState(
    val units: List<CurriculumUnit>,
    val completed: Set<String> = emptySet(),
    val masteryByTopic: Map<String, TopicMastery> = emptyMap(),
    val qaUnlocked: Boolean = false,
)

class MapViewModel(
    private val curriculum: CurriculumRepository,
    private val progress: ProgressRepository,
    private val mastery: TopicMasteryRepository,
    private val studentId: String,
    private val developerUnlock: StateFlow<Boolean> = MutableStateFlow(false),
) : ViewModel() {

    var state by mutableStateOf(
        MapUiState(
            units = curriculum.units(),
            completed = progress.completed(),
            qaUnlocked = developerUnlock.value,
        ),
    )
        private set

    init {
        viewModelScope.launch {
            progress.observeCompleted().collect { completed ->
                state = state.copy(completed = completed)
            }
        }
        viewModelScope.launch {
            mastery.observeForStudent(studentId).collect { topics ->
                state = state.copy(masteryByTopic = topics.associateBy { it.topic })
            }
        }
        viewModelScope.launch {
            developerUnlock.collect { enabled ->
                state = state.copy(qaUnlocked = enabled)
            }
        }
    }

    fun refresh() {
        state = state.copy(
            completed = progress.completed(),
            qaUnlocked = developerUnlock.value,
        )
    }

    fun globalNumber(nodeId: String): Int = curriculum.globalNumber(nodeId)

    fun isUnlocked(nodeId: String): Boolean {
        if (state.qaUnlocked) return true
        if (nodeId in state.completed) return true
        val previous = curriculum.previousNode(nodeId) ?: return true
        return previous.kind != NodeType.LESSON || previous.id in state.completed
    }

    fun nodeState(node: CurriculumNode): NodeVisualState = when {
        state.qaUnlocked -> NodeVisualState.AVAILABLE_QA
        node.id in state.completed -> NodeVisualState.COMPLETED
        isUnlocked(node.id) -> NodeVisualState.CURRENT
        else -> NodeVisualState.LOCKED
    }

    /** Porcentaje real de dominio del nodo, o null si todavía no hay intentos. */
    fun masteryPercent(node: CurriculumNode): Int? {
        val record = state.masteryByTopic[topicFor(node)] ?: return null
        if (record.totalAttempts == 0) return null
        return (record.calculateMastery() * 100).roundToInt()
    }

    fun lessonIdFor(node: CurriculumNode): String? = when (node) {
        is CurriculumNode.Lesson -> node.lesson.levelId.raw
        else -> null
    }

    private fun topicFor(node: CurriculumNode): String {
        val levelId: LevelId
        val operation: com.haru.math.domain.curriculum.Operation
        when (node) {
            is CurriculumNode.Lesson -> {
                levelId = node.lesson.levelId
                operation = node.lesson.operation
            }
            is CurriculumNode.Lab -> {
                levelId = LevelId(node.lab.unit, node.lab.levelNumber)
                operation = node.lab.operation
            }
            is CurriculumNode.Chest -> {
                levelId = LevelId(node.chest.unit, node.chest.levelNumber)
                operation = curriculum.levelSpec(levelId)?.operation
                    ?: com.haru.math.domain.curriculum.Operation.COUNT
            }
        }
        return TopicKeys.forLevel(levelId, operation)
    }
}

enum class NodeVisualState { LOCKED, CURRENT, COMPLETED, AVAILABLE_QA }
