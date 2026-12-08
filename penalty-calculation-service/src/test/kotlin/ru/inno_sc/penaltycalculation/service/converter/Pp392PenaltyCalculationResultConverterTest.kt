package ru.inno_sc.penaltycalculation.service.converter

import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392PenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportRevisionCaseDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportRevisionDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392ReportingDelayPenaltyDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392StageCompletionPenaltyDto
import ru.inno_sc.penaltycalculation.service.AbstractTest
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportRevisionCase
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392PenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392StageCompletionPenalty

class Pp392PenaltyCalculationResultConverterTest : AbstractTest() {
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

    val result = Pp392PenaltyCalculationResult(
      stageNumber = 4,
      contractNumber = "Г-0029",
      stageAmount = BigDecimal("1000000.25"),
      calculationDate = date("28.10.2026"),
      keyRatePercent = BigDecimal("14.50"),
      reportingDelayPenalty = Pp392ReportingDelayPenalty(
        reportPlannedSubmissionDate = date("10.11.2025"),
        reportActualSubmissionDate = date("12.11.2025"),
        initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
        grantReport = Pp392ReportInfo(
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
        extraBudgetReport = Pp392ReportInfo(
          reportApprovalDate = date("19.11.2025"),
          cases = emptyList(),
          totalOverdueDays = initialSubmissionDaysForCalculation + extraBudgetReportDays,
          totalDaysToExclude = extraBudgetReportDays,
          totalDaysForCalculation = initialSubmissionDaysForCalculation,
          overdueDaysRevisionsOnly = extraBudgetReportDays,
          daysToExcludeRevisionsOnly = extraBudgetReportDays,
          daysForCalculationRevisionsOnly = emptyList(),
        ),
        technicalReport = Pp392ReportInfo(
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
        penalty = BigDecimal("1933.34"),
        totalOverdueDaysRevisionsOnly = grantReportOverdueDays + technicalReportDays,
        totalDaysToExcludeRevisionsOnly = grantReportDaysToExclude,
        totalDaysForCalculationRevisionsOnly = grantReportDaysForCalculation + technicalReportDays,
      ),
      stageCompletionPenalty = Pp392StageCompletionPenalty(
        plannedCompletionDate = date("19.11.2025"),
        actualCompletionDate = date("20.11.2025"),
        overdueDays = technicalReportDays,
        penalty = BigDecimal("483.34"),
      ),
      totalDaysForCalculation = totalDaysForCalculation + technicalReportDays,
      totalPenalty = BigDecimal("2416.68"),
    )
    val expected = Pp392PenaltyCalculationResultDto(
      stageNumber = 4,
      contractNumber = "Г-0029",
      stageAmount = "1\u00a0000\u00a0000,25\u00a0₽",
      calculationDate = date("28.10.2026"),
      keyRatePercent = "14.5",
      reportingDelayPenalty = Pp392ReportingDelayPenaltyDto(
        initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
        grantReport = Pp392ReportRevisionDto(
          cases = listOf(
            Pp392ReportRevisionCaseDto(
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
        extraBudgetReport = Pp392ReportRevisionDto(
          cases = emptyList(),
          overdueDays = extraBudgetReportDays,
          daysToExclude = extraBudgetReportDays,
          daysForCalculation = emptyList(),
        ),
        technicalReport = Pp392ReportRevisionDto(
          cases = emptyList(),
          overdueDays = technicalReportDays,
          daysToExclude = emptyList(),
          daysForCalculation = technicalReportDays,
        ),
        totalOverdueDays = totalOverdueDays,
        totalDaysToExclude = totalDaysToExclude,
        totalDaysForCalculation = totalDaysForCalculation,
        penalty = "1\u00a0933,34\u00a0₽",
      ),
      stageCompletionPenalty = Pp392StageCompletionPenaltyDto(
        overdueDays = technicalReportDays,
        penalty = "483,34\u00a0₽",
      ),
      totalDaysForCalculation = totalDaysForCalculation + technicalReportDays,
      totalPenalty = "2\u00a0416,68\u00a0₽",
    )

    assertEquals(expected, result.toDto())
  }
}
