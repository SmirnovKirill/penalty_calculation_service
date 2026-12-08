package ru.inno_sc.penaltycalculation.service.converter

import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionKeyRatePeriodDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionPenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionCaseDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportRevisionDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionReportingDelayPenaltyDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionStageCompletionPenaltyDto
import ru.inno_sc.penaltycalculation.service.AbstractTest
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportRevisionCase
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionStageCompletionPenalty

class MerDecisionPenaltyCalculationResultConverterTest : AbstractTest() {
  @Test
  fun `converts calculation result to dto`() {
    val initialSubmissionDaysForCalculation = listOf(date("11.11.2025"), date("12.11.2025"))
    val grantReportOverdueDays = listOf(date("18.11.2025"), date("19.11.2025"))
    val grantReportDaysToExclude = listOf(date("19.11.2025"))
    val grantReportDaysForCalculation = listOf(date("18.11.2025"))
    val extraBudgetReportDays = listOf(date("18.11.2025"), date("19.11.2025"))
    val technicalReportDays = listOf(date("20.11.2025"))
    val totalOverdueDays = initialSubmissionDaysForCalculation + grantReportOverdueDays + technicalReportDays
    val totalDaysToExclude = listOf(date("19.11.2025"))
    val totalDaysForCalculation =
      initialSubmissionDaysForCalculation + grantReportDaysForCalculation + technicalReportDays

    val result = MerDecisionPenaltyCalculationResult(
      stageNumber = 4,
      contractNumber = "70-2026-000029",
      stageAmount = BigDecimal("1000000.25"),
      calculationDate = date("28.10.2026"),
      reportingDelayPenalty = MerDecisionReportingDelayPenalty(
        reportPlannedSubmissionDate = date("10.11.2025"),
        reportActualSubmissionDate = date("12.11.2025"),
        initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
        grantReport = MerDecisionReportInfo(
          reportApprovalDate = date("19.11.2025"),
          cases = listOf(
            ReportRevisionCase(
              caseNumber = 1,
              returnedForRevisionDate = date("12.11.2025"),
              plannedSubmissionDate = date("17.11.2025"),
              actualSubmissionDate = date("19.11.2025"),
              remarksCorrected = true,
              overdueDays = grantReportOverdueDays,
              daysToExclude = grantReportDaysToExclude,
              daysForCalculation = grantReportDaysForCalculation,
            )
          ),
          totalOverdueDays = initialSubmissionDaysForCalculation + grantReportOverdueDays,
          totalDaysToExclude = grantReportDaysToExclude,
          totalDaysForCalculation = initialSubmissionDaysForCalculation + grantReportDaysForCalculation,
          overdueDaysRevisionsOnly = grantReportOverdueDays,
          daysToExcludeRevisionsOnly = grantReportDaysToExclude,
          daysForCalculationRevisionsOnly = grantReportDaysForCalculation,
        ),
        extraBudgetReport = MerDecisionReportInfo(
          reportApprovalDate = date("19.11.2025"),
          cases = emptyList(),
          totalOverdueDays = initialSubmissionDaysForCalculation + extraBudgetReportDays,
          totalDaysToExclude = extraBudgetReportDays,
          totalDaysForCalculation = initialSubmissionDaysForCalculation,
          overdueDaysRevisionsOnly = extraBudgetReportDays,
          daysToExcludeRevisionsOnly = extraBudgetReportDays,
          daysForCalculationRevisionsOnly = emptyList(),
        ),
        technicalReport = MerDecisionReportInfo(
          reportApprovalDate = date("20.11.2025"),
          cases = emptyList(),
          totalOverdueDays = initialSubmissionDaysForCalculation + technicalReportDays,
          totalDaysToExclude = emptyList(),
          totalDaysForCalculation = initialSubmissionDaysForCalculation + technicalReportDays,
          overdueDaysRevisionsOnly = technicalReportDays,
          daysToExcludeRevisionsOnly = emptyList(),
          daysForCalculationRevisionsOnly = technicalReportDays,
        ),
        totalOverdueDays = totalOverdueDays,
        totalDaysToExclude = totalDaysToExclude,
        totalDaysForCalculation = totalDaysForCalculation,
        keyRatesByDay = mapOf(
          date("11.11.2025") to BigDecimal("17.00"),
          date("12.11.2025") to BigDecimal("16.50"),
          date("18.11.2025") to BigDecimal("16.50"),
          date("20.11.2025") to BigDecimal("16.50"),
        ),
        penalty = BigDecimal("2216.67"),
        totalOverdueDaysRevisionsOnly = grantReportOverdueDays + technicalReportDays,
        totalDaysToExcludeRevisionsOnly = grantReportDaysToExclude,
        totalDaysForCalculationRevisionsOnly = grantReportDaysForCalculation + technicalReportDays,
      ),
      stageCompletionPenalty = MerDecisionStageCompletionPenalty(
        plannedCompletionDate = date("19.11.2025"),
        actualCompletionDate = date("20.11.2025"),
        overdueDays = technicalReportDays,
        keyRatesByDay = mapOf(date("20.11.2025") to BigDecimal("16.50")),
        penalty = BigDecimal("550.00"),
      ),
      totalDaysForCalculation = totalDaysForCalculation + technicalReportDays,
      totalPenalty = BigDecimal("2766.67"),
    )
    val expected = MerDecisionPenaltyCalculationResultDto(
      stageNumber = 4,
      contractNumber = "70-2026-000029",
      stageAmount = "1\u00a0000\u00a0000,25\u00a0₽",
      calculationDate = date("28.10.2026"),
      reportingDelayPenalty = MerDecisionReportingDelayPenaltyDto(
        initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
        grantReport = MerDecisionReportRevisionDto(
          cases = listOf(
            MerDecisionReportRevisionCaseDto(
              caseNumber = 1,
              returnedForRevisionDate = date("12.11.2025"),
              plannedSubmissionDate = date("17.11.2025"),
              actualSubmissionDate = date("19.11.2025"),
              remarksCorrected = true,
              overdueDays = grantReportOverdueDays,
              daysToExclude = grantReportDaysToExclude,
              daysForCalculation = grantReportDaysForCalculation,
            )
          ),
          overdueDays = grantReportOverdueDays,
          daysToExclude = grantReportDaysToExclude,
          daysForCalculation = grantReportDaysForCalculation,
        ),
        extraBudgetReport = MerDecisionReportRevisionDto(
          cases = emptyList(),
          overdueDays = extraBudgetReportDays,
          daysToExclude = extraBudgetReportDays,
          daysForCalculation = emptyList(),
        ),
        technicalReport = MerDecisionReportRevisionDto(
          cases = emptyList(),
          overdueDays = technicalReportDays,
          daysToExclude = emptyList(),
          daysForCalculation = technicalReportDays,
        ),
        totalOverdueDays = totalOverdueDays,
        totalDaysToExclude = totalDaysToExclude,
        totalDaysForCalculation = totalDaysForCalculation,
        keyRatePeriods = listOf(
          MerDecisionKeyRatePeriodDto(date("11.11.2025"), date("11.11.2025"), 1, "17"),
          MerDecisionKeyRatePeriodDto(date("12.11.2025"), date("12.11.2025"), 1, "16.5"),
          MerDecisionKeyRatePeriodDto(date("18.11.2025"), date("18.11.2025"), 1, "16.5"),
          MerDecisionKeyRatePeriodDto(date("20.11.2025"), date("20.11.2025"), 1, "16.5"),
        ),
        penalty = "2\u00a0216,67\u00a0₽",
      ),
      stageCompletionPenalty = MerDecisionStageCompletionPenaltyDto(
        overdueDays = technicalReportDays,
        keyRatePeriods = listOf(MerDecisionKeyRatePeriodDto(date("20.11.2025"), date("20.11.2025"), 1, "16.5")),
        penalty = "550,00\u00a0₽",
      ),
      totalDaysForCalculation = totalDaysForCalculation + technicalReportDays,
      totalPenalty = "2\u00a0766,67\u00a0₽",
    )

    assertEquals(expected, result.toDto())
  }
}
