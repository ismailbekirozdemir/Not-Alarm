package com.notalarm.app.domain.alarm

import com.notalarm.app.core.database.entity.AlarmEntity
import com.notalarm.app.core.model.DismissChallengeType
import com.notalarm.app.core.model.MathDifficulty

sealed interface DismissChallenge {
    data object Swipe : DismissChallenge

    data class Math(
        val difficulty: MathDifficulty,
        val count: Int
    ) : DismissChallenge

    data class Typing(
        val promptText: String
    ) : DismissChallenge

    data class Shake(
        val requiredShakes: Int
    ) : DismissChallenge

    companion object {
        const val DEFAULT_TYPING_PROMPT = "Bugün odaklı ve sakin bir başlangıç yapıyorum"

        fun fromAlarm(
            alarm: AlarmEntity,
            linkedNoteTitle: String? = null
        ): DismissChallenge {
            return when (alarm.challengeType) {
                DismissChallengeType.SWIPE -> Swipe
                DismissChallengeType.MATH -> Math(
                    difficulty = alarm.challengeDifficulty,
                    count = alarm.challengeCount.coerceIn(1, 10)
                )
                DismissChallengeType.TYPING -> {
                    val custom = alarm.challengeCustomText.trim()
                    val prompt = when {
                        custom.isNotEmpty() -> custom
                        !linkedNoteTitle.isNullOrBlank() -> linkedNoteTitle.trim()
                        else -> DEFAULT_TYPING_PROMPT
                    }
                    Typing(promptText = prompt)
                }
                DismissChallengeType.SHAKE -> Shake(
                    requiredShakes = (alarm.challengeCount * 4).coerceIn(8, 40)
                )
            }
        }
    }
}
