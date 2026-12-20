package com.sarkariform.app.utils

import java.time.LocalDate
import java.time.Period

data class AgeCalculationResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val formatted: String,
    val isEligible: Boolean?,
    val eligibilityReason: String
)

object AgeCalculator {
    fun calculate(
        dob: LocalDate,
        cutoffDate: LocalDate,
        minAge: Int? = null,
        maxAge: Int? = null
    ): AgeCalculationResult {
        require(!cutoffDate.isBefore(dob)) {
            "Cut-off date cannot be earlier than Date of Birth."
        }
        val period = Period.between(dob, cutoffDate)
        val formatted = "${period.years} Years, ${period.months} Months, ${period.days} Days"

        var eligible: Boolean? = null
        var reason = "Age calculated against cut-off date."

        if (minAge != null || maxAge != null) {
            val tooYoung = minAge != null && period.years < minAge
            val tooOld = maxAge != null && (
                period.years > maxAge ||
                    (period.years == maxAge && (period.months > 0 || period.days > 0))
                )
            when {
                tooYoung -> {
                    eligible = false
                    reason = "Underage: minimum required age is $minAge years."
                }
                tooOld -> {
                    eligible = false
                    reason = "Overage for unreserved limit ($maxAge yrs); check category relaxation."
                }
                else -> {
                    eligible = true
                    reason = "Eligible as per general age criteria."
                }
            }
        }

        return AgeCalculationResult(
            years = period.years,
            months = period.months,
            days = period.days,
            formatted = formatted,
            isEligible = eligible,
            eligibilityReason = reason
        )
    }
}
