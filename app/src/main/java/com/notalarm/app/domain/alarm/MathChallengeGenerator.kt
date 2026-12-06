package com.notalarm.app.domain.alarm

import com.notalarm.app.core.model.MathDifficulty
import kotlin.random.Random

data class MathProblem(
    val expression: String,
    val answer: Int
)

object MathChallengeGenerator {

    fun generate(
        difficulty: MathDifficulty,
        random: Random = Random.Default
    ): MathProblem {
        return when (difficulty) {
            MathDifficulty.EASY -> {
                val isAddition = random.nextBoolean()
                if (isAddition) {
                    val a = random.nextInt(12, 50)
                    val b = random.nextInt(11, 49)
                    MathProblem("$a + $b", a + b)
                } else {
                    val b = random.nextInt(11, 40)
                    val a = random.nextInt(b + 5, 89)
                    MathProblem("$a - $b", a - b)
                }
            }

            MathDifficulty.MEDIUM -> {
                val a = random.nextInt(4, 13)
                val b = random.nextInt(3, 13)
                val c = random.nextInt(5, 36)
                val addTail = random.nextBoolean() || (a * b <= c)
                if (addTail) {
                    MathProblem("$a × $b + $c", a * b + c)
                } else {
                    MathProblem("$a × $b - $c", a * b - c)
                }
            }

            MathDifficulty.HARD -> {
                val a = random.nextInt(12, 26)
                val b = random.nextInt(6, 16)
                val c = random.nextInt(15, 86)
                MathProblem("$a × $b + $c", a * b + c)
            }
        }
    }

    fun generateBatch(
        difficulty: MathDifficulty,
        count: Int,
        random: Random = Random.Default
    ): List<MathProblem> {
        val safeCount = count.coerceIn(1, 10)
        return List(safeCount) { generate(difficulty, random) }
    }
}
