package com.negk01.mentalmath.presentation.game

import com.negk01.mentalmath.domain.model.GameSessionResult

enum class TimerUrgency { NORMAL, WARNING, CRITICAL }

data class GameUiState(
    val currentRound: Int = 1,
    val totalRounds: Int = 6,
    val timeLeftSeconds: Int = 30,
    val totalRoundSeconds: Int = 30,
    val questionText: String = "",
    val answerInput: String = "",
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val lastAnswerCorrect: Boolean? = null,
    val isInputLocked: Boolean = false,
    val sessionResult: GameSessionResult? = null,
    val hasSession: Boolean = false,
    val savedRecordId: Long? = null
) {
    val timerUrgency: TimerUrgency get() {
        val criticalThreshold = (totalRoundSeconds * 0.15f).toInt().coerceAtLeast(3)
        val warningThreshold = (totalRoundSeconds * 0.30f).toInt().coerceAtLeast(6)
        return when {
            timeLeftSeconds <= criticalThreshold -> TimerUrgency.CRITICAL
            timeLeftSeconds <= warningThreshold -> TimerUrgency.WARNING
            else -> TimerUrgency.NORMAL
        }
    }
}
