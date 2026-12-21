package com.example.domain.engine

import kotlin.math.roundToInt

enum class SpreadVerdict(val label: String) {
    FAIR("Fair • Matches Expected"),
    SLIGHT("Slightly Above Expected"),
    HIGH("Hidden Spread Detected")
}

data class StatementCheckResult(
    val foreignAmount: Double,
    val currencyCode: String,
    val baseRateToPkr: Double,
    val expectedBasePkr: Int,
    val expectedFxFeePkr: Int,
    val expectedWhtPkr: Int,
    val expectedTotalPkr: Int,
    val actualChargedPkr: Int,
    val differencePkr: Int,
    val hiddenSpreadPercent: Double,
    val effectiveRatePerUnit: Double,
    val verdict: SpreadVerdict
)

object StatementCheckerEngine {

    fun check(
        foreignAmount: Double,
        currencyCode: String,
        baseRateToPkr: Double,
        cardFxMarkupPercent: Double,
        whtPercent: Double,
        actualChargedPkr: Int
    ): StatementCheckResult? {
        if (foreignAmount <= 0.0 || baseRateToPkr <= 0.0 || actualChargedPkr <= 0) return null

        val expectedBasePkr = (foreignAmount * baseRateToPkr).roundToInt()
        val expectedFxFeePkr = (expectedBasePkr * (cardFxMarkupPercent.coerceAtLeast(0.0) / 100.0)).roundToInt()
        val expectedWhtPkr = (expectedBasePkr * (whtPercent.coerceAtLeast(0.0) / 100.0)).roundToInt()
        val expectedTotalPkr = expectedBasePkr + expectedFxFeePkr + expectedWhtPkr

        val diff = actualChargedPkr - expectedTotalPkr
        val spreadPct = if (expectedBasePkr > 0) (diff.toDouble() / expectedBasePkr.toDouble()) * 100.0 else 0.0
        val effectiveRate = actualChargedPkr.toDouble() / foreignAmount

        val verdict = when {
            spreadPct <= 1.2 -> SpreadVerdict.FAIR
            spreadPct <= 3.0 -> SpreadVerdict.SLIGHT
            else -> SpreadVerdict.HIGH
        }

        return StatementCheckResult(
            foreignAmount = foreignAmount,
            currencyCode = currencyCode,
            baseRateToPkr = baseRateToPkr,
            expectedBasePkr = expectedBasePkr,
            expectedFxFeePkr = expectedFxFeePkr,
            expectedWhtPkr = expectedWhtPkr,
            expectedTotalPkr = expectedTotalPkr,
            actualChargedPkr = actualChargedPkr,
            differencePkr = diff,
            hiddenSpreadPercent = spreadPct,
            effectiveRatePerUnit = effectiveRate,
            verdict = verdict
        )
    }
}
