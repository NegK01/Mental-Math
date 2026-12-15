package com.negk01.mentalmath.domain.game

import com.negk01.mentalmath.domain.model.Difficulty
import com.negk01.mentalmath.domain.model.Operator
import com.negk01.mentalmath.domain.model.Question
import kotlin.random.Random

object QuestionGenerator {
    fun generateSession(
        difficulty: Difficulty,
        totalRounds: Int,
        random: Random = Random.Default
    ): List<Question> {
        if (totalRounds <= 0) return emptyList()
        return SessionGenerator(random).generate(difficulty, totalRounds)
    }
}

private class SessionGenerator(val random: Random) {
    fun generate(difficulty: Difficulty, totalRounds: Int): List<Question> = when (difficulty) {
        Difficulty.EASY -> buildEasySession(totalRounds)
        Difficulty.MEDIUM -> buildMediumSession(totalRounds)
        Difficulty.HARD -> buildHardSession(totalRounds)
    }

    private fun buildEasySession(totalRounds: Int): List<Question> {
        val stretchRound = if (totalRounds >= 5) (4..5).pick() else -1
        val basicRoundCount = if (stretchRound > 0) totalRounds - 1 else totalRounds
        val basicOperators = balancedSelection(Operator.entries, basicRoundCount).iterator()

        val questions = ArrayList<Question>(totalRounds)
        for (round in 1..totalRounds) {
            if (round == stretchRound) {
                questions.addAvoidingConsecutiveDuplicate { easyStretchQuestion() }
            } else {
                val operator = basicOperators.next()
                questions.addAvoidingConsecutiveDuplicate { easyBasicQuestion(operator) }
            }
        }
        return questions
    }

    private fun easyBasicQuestion(operator: Operator): Question = when (operator) {
        Operator.ADD -> twoNumberAdd(3..30, 3..30)
        Operator.SUBTRACT -> twoNumberSubtract(3..30, minDifference = 2)
        Operator.MULTIPLY -> twoNumberMultiply(2..10, 2..10)
        Operator.DIVIDE -> twoNumberDivide(quotientRange = 2..10, divisorRange = 2..10)
    }

    private fun easyStretchQuestion(): Question = if (random.nextBoolean()) {
        threeNumberAdd(3..10, 3..10, 3..10)
    } else {
        subtractThenAdd(subtractionRange = 4..14, minDifference = 2, addedRange = 3..10)
    }

    private enum class MediumRoundType {
        BASIC,
        COMPOUND,
        STRETCH
    }

    private fun buildMediumSession(totalRounds: Int): List<Question> {
        val roundSchedule = mediumRoundSchedule(totalRounds)
        val basicOperators = balancedSelection(Operator.entries, roundSchedule.count { it == MediumRoundType.BASIC }).iterator()
        val compoundOperators = balancedSelection(Operator.entries, roundSchedule.count { it == MediumRoundType.COMPOUND }).iterator()

        val questions = ArrayList<Question>(totalRounds)
        for (roundType in roundSchedule) {
            when (roundType) {
                MediumRoundType.BASIC -> {
                    val operator = basicOperators.next()
                    questions.addAvoidingConsecutiveDuplicate { mediumBasicQuestion(operator) }
                }
                MediumRoundType.COMPOUND -> {
                    val operator = compoundOperators.next()
                    questions.addAvoidingConsecutiveDuplicate { mediumCompoundQuestion(operator) }
                }
                MediumRoundType.STRETCH -> {
                    questions.addAvoidingConsecutiveDuplicate { mediumStretchQuestion() }
                }
            }
        }
        return questions
    }

    private fun mediumRoundSchedule(totalRounds: Int): List<MediumRoundType> {
        val basicBeforeCompound = random.nextBoolean()
        val defaultTenRoundSchedule = listOf(
            MediumRoundType.BASIC,
            MediumRoundType.COMPOUND,
            if (basicBeforeCompound) MediumRoundType.BASIC else MediumRoundType.COMPOUND,
            if (basicBeforeCompound) MediumRoundType.COMPOUND else MediumRoundType.BASIC,
            MediumRoundType.COMPOUND,
            MediumRoundType.STRETCH,
            MediumRoundType.BASIC,
            MediumRoundType.COMPOUND,
            MediumRoundType.STRETCH,
            MediumRoundType.BASIC
        )
        return List(totalRounds) { roundIndex ->
            defaultTenRoundSchedule.getOrElse(roundIndex) {
                if (roundIndex % 2 == 0) MediumRoundType.COMPOUND else MediumRoundType.BASIC
            }
        }
    }

    private fun mediumBasicQuestion(operator: Operator): Question = when (operator) {
        Operator.ADD -> twoNumberAdd(16..55, 14..48)
        Operator.SUBTRACT -> twoNumberSubtract(18..58, minDifference = 7)
        Operator.MULTIPLY -> {
            val leftFactor = pickExcluding(4..12, 10)
            val rightFactor = (3..9).pick()
            Question("$leftFactor × $rightFactor", leftFactor * rightFactor, Operator.MULTIPLY)
        }
        Operator.DIVIDE -> {
            val quotient = pickExcluding(4..12, 10)
            val divisor = (3..9).pick()
            val dividend = quotient * divisor
            Question("$dividend ÷ $divisor", quotient, Operator.DIVIDE)
        }
    }

    private fun mediumCompoundQuestion(operator: Operator): Question = when (operator) {
        Operator.ADD -> threeNumberAdd(12..28, 8..18, 6..15)
        Operator.SUBTRACT -> subtractThenAdd(subtractionRange = 14..36, minDifference = 4, addedRange = 5..14)
        Operator.MULTIPLY -> {
            val leftFactor = (4..11).pick()
            val rightFactor = (3..8).pick()
            val product = leftFactor * rightFactor
            if (random.nextBoolean()) {
                val added = (4..18).pick()
                Question("$leftFactor × $rightFactor + $added", product + added, Operator.MULTIPLY)
            } else {
                val subtracted = (4..minOf(18, product - 2)).pick()
                Question("$leftFactor × $rightFactor - $subtracted", product - subtracted, Operator.MULTIPLY)
            }
        }
        Operator.DIVIDE -> {
            val quotient = (3..10).pick()
            val divisor = (3..9).pick()
            val dividend = quotient * divisor
            if (quotient >= 5 && random.nextInt(3) == 0) {
                val subtracted = (2..<quotient).pick()
                Question("$dividend ÷ $divisor - $subtracted", quotient - subtracted, Operator.DIVIDE)
            } else {
                val added = (5..18).pick()
                Question("$dividend ÷ $divisor + $added", quotient + added, Operator.DIVIDE)
            }
        }
    }

    private fun mediumStretchQuestion(): Question = when ((1..3).pick()) {
        1 -> {
            val added = (7..19).pick()
            val leftFactor = (3..9).pick()
            val rightFactor = (3..7).pick()
            Question(
                expression = "$added + $leftFactor × $rightFactor",
                correctAnswer = added + leftFactor * rightFactor,
                operator = Operator.MULTIPLY
            )
        }
        2 -> twoDigitTimesOneDigitPlusOrMinus()
        else -> {
            val added = (7..19).pick()
            val quotient = (4..10).pick()
            val divisor = (3..9).pick()
            val dividend = quotient * divisor
            Question(
                expression = "$added + $dividend ÷ $divisor",
                correctAnswer = added + quotient,
                operator = Operator.DIVIDE
            )
        }
    }

    private enum class HardQuestionType(val isBreather: Boolean) {
        ADD_CHAIN(isBreather = true),
        SUBTRACT_CHAIN(isBreather = true),
        PARENTHESES_MULTIPLY(isBreather = false),
        PARENTHESES_DIVIDE(isBreather = false),
        COMPOUND_MULTIPLY(isBreather = false),
        COMPOUND_DIVIDE(isBreather = false)
    }

    private fun buildHardSession(totalRounds: Int): List<Question> {
        val questions = ArrayList<Question>(totalRounds)
        for (questionType in hardRoundSchedule(totalRounds)) {
            questions.addAvoidingConsecutiveDuplicate { hardQuestion(questionType) }
        }
        return questions
    }

    private fun hardRoundSchedule(totalRounds: Int): List<HardQuestionType> {
        val (breatherTypes, peakTypes) = balancedSelection(HardQuestionType.entries, totalRounds)
            .partition { it.isBreather }
        val breathers = ArrayDeque(breatherTypes)
        val peaks = ArrayDeque(peakTypes)

        val gentlestPeak = HardQuestionType.PARENTHESES_DIVIDE
        val gentlestPeakIndex = peaks.indexOf(gentlestPeak)
        if (gentlestPeakIndex > 0) {
            peaks.addFirst(peaks.removeAt(gentlestPeakIndex))
        }
        return interleavePeaksAndBreathers(peaks, breathers)
    }

    private fun interleavePeaksAndBreathers(
        peaks: ArrayDeque<HardQuestionType>,
        breathers: ArrayDeque<HardQuestionType>
    ): List<HardQuestionType> {
        val maxConsecutivePeaks = 2
        val peaksPerBreather = 2
        val schedule = ArrayList<HardQuestionType>(peaks.size + breathers.size)
        var consecutivePeaks = 0

        val openWithPeak = peaks.isNotEmpty() && random.nextBoolean()
        if (openWithPeak) {
            schedule.add(peaks.removeFirst())
            consecutivePeaks = 1
        } else if (breathers.isNotEmpty()) {
            schedule.add(breathers.removeFirst())
        }

        while (peaks.isNotEmpty() || breathers.isNotEmpty()) {
            val reachedPeakLimit = consecutivePeaks >= maxConsecutivePeaks
            val breathersNeedSpreading = peaks.size <= breathers.size * peaksPerBreather
            val takeBreather = breathers.isNotEmpty() &&
                (peaks.isEmpty() || reachedPeakLimit || breathersNeedSpreading)

            if (takeBreather) {
                schedule.add(breathers.removeFirst())
                consecutivePeaks = 0
            } else {
                schedule.add(peaks.removeFirst())
                consecutivePeaks++
            }
        }
        return schedule
    }

    private fun hardQuestion(type: HardQuestionType): Question = when (type) {
        HardQuestionType.ADD_CHAIN -> {
            if (random.nextBoolean()) {
                threeNumberAdd(22..48, 16..38, 12..30)
            } else {
                val first = (22..48).pick()
                val second = (16..38).pick()
                val subtracted = pickExcluding(12..30, first, second)
                Question("$first + $second - $subtracted", first + second - subtracted, Operator.ADD)
            }
        }
        HardQuestionType.SUBTRACT_CHAIN -> {
            val start = (42..78).pick()
            val subtracted = (16..minOf(36, start - 8)).pick()
            val added = pickExcluding(12..31, subtracted)
            Question("$start - $subtracted + $added", start - subtracted + added, Operator.SUBTRACT)
        }
        HardQuestionType.PARENTHESES_MULTIPLY -> {
            val firstAddend = (5..12).pick()
            val secondAddend = (3..8).pick()
            val multiplier = (3..7).pick()
            Question(
                expression = "($firstAddend + $secondAddend) × $multiplier",
                correctAnswer = (firstAddend + secondAddend) * multiplier,
                operator = Operator.MULTIPLY
            )
        }
        HardQuestionType.PARENTHESES_DIVIDE -> {
            val quotient = (4..10).pick()
            val divisor = (3..9).pick()
            val sum = quotient * divisor
            val firstAddendRange = 4..(sum - 4)
            val firstAddend = if (sum % 2 == 0) {
                pickExcluding(firstAddendRange, sum / 2)
            } else {
                firstAddendRange.pick()
            }
            val secondAddend = sum - firstAddend
            Question(
                expression = "($firstAddend + $secondAddend) ÷ $divisor",
                correctAnswer = quotient,
                operator = Operator.DIVIDE
            )
        }
        HardQuestionType.COMPOUND_MULTIPLY -> {
            if (random.nextInt(100) < 35) {
                twoDigitTimesOneDigitPlusOrMinus()
            } else if (random.nextBoolean()) {
                val added = (6..24).pick()
                val leftFactor = (4..12).pick()
                val rightFactor = (3..9).pick()
                Question(
                    expression = "$added + $leftFactor × $rightFactor",
                    correctAnswer = added + leftFactor * rightFactor,
                    operator = Operator.MULTIPLY
                )
            } else {
                val leftFactor = (5..12).pick()
                val rightFactor = (3..9).pick()
                val product = leftFactor * rightFactor
                val subtracted = (5..minOf(24, product - 4)).pick()
                Question(
                    expression = "$leftFactor × $rightFactor - $subtracted",
                    correctAnswer = product - subtracted,
                    operator = Operator.MULTIPLY
                )
            }
        }
        HardQuestionType.COMPOUND_DIVIDE -> {
            val divisor = (3..10).pick()
            val quotient = (4..12).pick()
            val dividend = quotient * divisor
            when ((1..3).pick()) {
                1 -> {
                    val added = (8..32).pick()
                    Question("$added + $dividend ÷ $divisor", added + quotient, Operator.DIVIDE)
                }
                2 -> {
                    val added = (8..32).pick()
                    Question("$dividend ÷ $divisor + $added", quotient + added, Operator.DIVIDE)
                }
                else -> {
                    val start = ((quotient + 6)..38).pick()
                    Question("$start - $dividend ÷ $divisor", start - quotient, Operator.DIVIDE)
                }
            }
        }
    }

    private fun twoNumberAdd(firstRange: IntRange, secondRange: IntRange): Question {
        val first = firstRange.pick()
        val second = secondRange.pick()
        return Question("$first + $second", first + second, Operator.ADD)
    }

    private fun twoNumberSubtract(range: IntRange, minDifference: Int): Question {
        val (start, subtracted) = pairWithMinDifference(range, minDifference)
        return Question("$start - $subtracted", start - subtracted, Operator.SUBTRACT)
    }

    private fun twoNumberMultiply(leftFactorRange: IntRange, rightFactorRange: IntRange): Question {
        val leftFactor = leftFactorRange.pick()
        val rightFactor = rightFactorRange.pick()
        return Question("$leftFactor × $rightFactor", leftFactor * rightFactor, Operator.MULTIPLY)
    }

    private fun twoNumberDivide(quotientRange: IntRange, divisorRange: IntRange): Question {
        val quotient = quotientRange.pick()
        val divisor = divisorRange.pick()
        val dividend = quotient * divisor
        return Question("$dividend ÷ $divisor", quotient, Operator.DIVIDE)
    }

    private fun threeNumberAdd(
        firstRange: IntRange,
        secondRange: IntRange,
        thirdRange: IntRange
    ): Question {
        val first = firstRange.pick()
        val second = secondRange.pick()
        val third = thirdRange.pick()
        return Question("$first + $second + $third", first + second + third, Operator.ADD)
    }

    private fun subtractThenAdd(
        subtractionRange: IntRange,
        minDifference: Int,
        addedRange: IntRange
    ): Question {
        val (start, subtracted) = pairWithMinDifference(subtractionRange, minDifference)
        val added = pickExcluding(addedRange, subtracted)
        return Question("$start - $subtracted + $added", start - subtracted + added, Operator.SUBTRACT)
    }

    private fun twoDigitTimesOneDigitPlusOrMinus(): Question {
        val twoDigitFactor = (13..16).pick()
        val oneDigitFactor = (3..6).pick()
        val product = twoDigitFactor * oneDigitFactor
        val adjustment = (4..15).pick()
        return if (random.nextBoolean()) {
            Question("$twoDigitFactor × $oneDigitFactor + $adjustment", product + adjustment, Operator.MULTIPLY)
        } else {
            Question("$twoDigitFactor × $oneDigitFactor - $adjustment", product - adjustment, Operator.MULTIPLY)
        }
    }

    private fun MutableList<Question>.addAvoidingConsecutiveDuplicate(createQuestion: () -> Question) {
        val maxAttempts = 12
        val previousNormalized = lastOrNull()?.let { normalizeSwappableOperands(it.expression) }
        var candidate = createQuestion()
        var attempts = 1
        while (
            attempts < maxAttempts &&
            previousNormalized != null &&
            normalizeSwappableOperands(candidate.expression) == previousNormalized
        ) {
            candidate = createQuestion()
            attempts++
        }
        add(candidate)
    }

    private fun normalizeSwappableOperands(expression: String): String {
        val parts = expression.split(" ")
        if (parts.size != 3) return expression

        val (leftText, operatorSymbol, rightText) = parts
        if (operatorSymbol != "+" && operatorSymbol != "×") return expression

        val left = leftText.toIntOrNull() ?: return expression
        val right = rightText.toIntOrNull() ?: return expression
        return "${minOf(left, right)} $operatorSymbol ${maxOf(left, right)}"
    }

    private fun <T> balancedSelection(items: List<T>, count: Int): List<T> {
        if (count <= 0) return emptyList()
        val pool = ArrayList<T>(count + items.size)
        while (pool.size < count) {
            pool.addAll(items.shuffled(random))
        }
        return pool.take(count).shuffled(random)
    }

    private fun pairWithMinDifference(range: IntRange, minDifference: Int): Pair<Int, Int> {
        require(range.last - range.first >= minDifference) {
            "Range $range cannot satisfy minDifference=$minDifference"
        }
        while (true) {
            val first = range.pick()
            val second = range.pick()
            val high = maxOf(first, second)
            val low = minOf(first, second)
            if (high - low >= minDifference) return high to low
        }
    }

    private fun pickExcluding(range: IntRange, vararg excluded: Int): Int =
        range.filter { it !in excluded }.random(random)

    private fun IntRange.pick(): Int = random(random)
}
