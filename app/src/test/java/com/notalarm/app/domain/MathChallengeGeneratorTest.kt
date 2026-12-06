package com.notalarm.app.domain

import com.notalarm.app.core.model.MathDifficulty
import com.notalarm.app.domain.alarm.MathChallengeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathChallengeGeneratorTest {

    @Test
    fun allDifficulties_produceValidPositiveExpressionsAndExactAnswers() {
        val rng = Random(42)
        MathDifficulty.entries.forEach { difficulty ->
            val batch = MathChallengeGenerator.generateBatch(difficulty, count = 5, random = rng)
            assertEquals(5, batch.size)
            batch.forEach { problem ->
                assertTrue("Expected positive answer for ${problem.expression}", problem.answer > 0)
                assertEquals(problem.answer, evaluateSimpleExpression(problem.expression))
            }
        }
    }

    private fun evaluateSimpleExpression(expr: String): Int {
        val tokens = expr.split(" ")
        return when (tokens.size) {
            3 -> {
                val a = tokens[0].toInt()
                val b = tokens[2].toInt()
                if (tokens[1] == "+") a + b else a - b
            }
            5 -> {
                val a = tokens[0].toInt()
                val b = tokens[2].toInt()
                val c = tokens[4].toInt()
                val mul = a * b
                if (tokens[3] == "+") mul + c else mul - c
            }
            else -> error("Unexpected expression format: $expr")
        }
    }
}
