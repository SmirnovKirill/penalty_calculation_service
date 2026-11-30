package ru.inno_sc.penaltycalculation.service.service

import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP
import java.time.Clock
import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.CalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.request.DaysToExcludeDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.PenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportRevisionCase
import ru.inno_sc.penaltycalculation.service.domain.calculation.ReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.domain.calculation.StageCompletionPenalty
import ru.inno_sc.penaltycalculation.service.validation.PenaltyCalculationValidator

class PenaltyCalculationService(
  private val reportRevisionPlannedDateService: ReportRevisionPlannedDateService,
  private val keyRateService: KeyRateService,
  private val validator: PenaltyCalculationValidator,
  private val clock: Clock,
) {
  fun calculate(request: CalculatePenaltyRequestDto): PenaltyCalculationResult {
    validator.validate(request, LocalDate.now(clock))
    val keyRatePercent = keyRateService.rateOn(request.calculationDate)

    val reportingDelayPenalty = calculateReportingDelayPenalty(request)
    val stageCompletionPenalty = calculateStageCompletionPenalty(request)
    val totalDaysForCalculation = reportingDelayPenalty.totalDaysForCalculation + stageCompletionPenalty.overdueDays

    return PenaltyCalculationResult(
      contractNumber = request.contractNumber,
      calculationDate = request.calculationDate,
      stageAmount = request.stageAmount,
      keyRatePercent = keyRatePercent,
      reportingDelayPenalty = reportingDelayPenalty,
      stageCompletionPenalty = stageCompletionPenalty,
      stageNumber = request.stageNumber,
      totalDaysForCalculation = totalDaysForCalculation,
      totalPenalty = reportingDelayPenalty.penalty + stageCompletionPenalty.penalty,
    )
  }

  fun calculateReportingDelayPenalty(request: CalculatePenaltyRequestDto): ReportingDelayPenalty {
    val initialSubmissionDaysForCalculation =
      getCalendarOverdueDays(request.reportPlannedSubmissionDate, request.reportActualSubmissionDate)
    val grantReport = getReportInfo(
      reportApprovalDate = request.grantReport.reportApprovalDate,
      cases = request.grantReport.cases,
      daysToExclude = getDaysToExclude(request.grantReport.daysToExclude).toSet(),
      initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
    )
    val extraBudgetReport = getReportInfo(
      reportApprovalDate = request.extraBudgetReport.reportApprovalDate,
      cases = request.extraBudgetReport.cases,
      daysToExclude = getDaysToExclude(request.extraBudgetReport.daysToExclude).toSet(),
      initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
    )
    val technicalReport = getReportInfo(
      reportApprovalDate = request.technicalReport.reportApprovalDate,
      cases = request.technicalReport.cases,
      daysToExclude = getDaysToExclude(request.technicalReport.daysToExclude).toSet(),
      initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
    )
    val reports = listOf(grantReport, extraBudgetReport, technicalReport)
    val totalOverdueDaysRevisionsOnly = reports.flatMap { it.overdueDaysRevisionsOnly }.distinct().sorted()
    val totalDaysForCalculationRevisionsOnly = reports.flatMap { it.daysForCalculationRevisionsOnly }.distinct().sorted()
    val totalOverdueDays = reports.flatMap { it.totalOverdueDays }.distinct().sorted()
    val totalDaysForCalculation = reports.flatMap { it.totalDaysForCalculation }.distinct().sorted()
    val totalDaysToExclude = totalOverdueDays.filterNot { it in totalDaysForCalculation }
    return ReportingDelayPenalty(
      reportPlannedSubmissionDate = request.reportPlannedSubmissionDate,
      reportActualSubmissionDate = request.reportActualSubmissionDate,
      initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
      grantReport = grantReport,
      extraBudgetReport = extraBudgetReport,
      technicalReport = technicalReport,
      totalOverdueDays = totalOverdueDays,
      totalDaysToExclude = totalDaysToExclude,
      totalDaysForCalculation = totalDaysForCalculation,
      penalty = calculatePenalty(request.stageAmount, keyRateService.rateOn(request.calculationDate), totalDaysForCalculation.size),
      totalOverdueDaysRevisionsOnly = totalOverdueDaysRevisionsOnly,
      totalDaysToExcludeRevisionsOnly = totalOverdueDaysRevisionsOnly - totalDaysForCalculationRevisionsOnly.toSet(),
      totalDaysForCalculationRevisionsOnly = totalDaysForCalculationRevisionsOnly,
    )
  }

  private fun getCalendarOverdueDays(planned: LocalDate, actual: LocalDate): List<LocalDate> = if (actual.isAfter(planned)) {
    planned.plusDays(1).datesUntil(actual.plusDays(1)).toList()
  } else {
    emptyList()
  }

  private fun getReportInfo(
    reportApprovalDate: LocalDate,
    cases: List<ReportCaseDto>,
    daysToExclude: Set<LocalDate>,
    initialSubmissionDaysForCalculation: List<LocalDate>,
  ): ReportInfo {
    val reportRevisionCases = calculateReportRevisionCase(cases, daysToExclude)
    val overdueDaysRevisionsOnly = reportRevisionCases.flatMap { it.overdueDays }.distinct().sorted()
    val daysForCalculationRevisionsOnly = reportRevisionCases.flatMap { it.daysForCalculation }.distinct().sorted()
    val totalOverdueDays = (initialSubmissionDaysForCalculation + overdueDaysRevisionsOnly).distinct().sorted()
    val totalDaysForCalculation = (initialSubmissionDaysForCalculation + daysForCalculationRevisionsOnly).distinct().sorted()
    return ReportInfo(
      reportApprovalDate = reportApprovalDate,
      cases = reportRevisionCases,
      totalOverdueDays = totalOverdueDays,
      totalDaysToExclude = totalOverdueDays - totalDaysForCalculation.toSet(),
      totalDaysForCalculation = totalDaysForCalculation,
      overdueDaysRevisionsOnly = overdueDaysRevisionsOnly,
      daysToExcludeRevisionsOnly = reportRevisionCases.flatMap { it.daysToExclude }.distinct().sorted(),
      daysForCalculationRevisionsOnly = daysForCalculationRevisionsOnly,
    )
  }

  private fun calculateReportRevisionCase(cases: List<ReportCaseDto>, daysToExclude: Set<LocalDate>): List<ReportRevisionCase> {
    val result = mutableListOf<ReportRevisionCase>()
    for ((returnedForRevisionDate, actualSubmissionDate, remarksCorrected) in cases) {
      val previous = result.lastOrNull()
      val caseNumber = when {
        previous == null -> 1
        previous.remarksCorrected -> previous.caseNumber + 1
        else -> previous.caseNumber
      }
      val plannedSubmissionDate = if (previous != null && !previous.remarksCorrected) {
        // Неисправленная попытка не завершает кейс и не даёт нового срока.
        previous.plannedSubmissionDate
      } else {
        reportRevisionPlannedDateService.getReportRevisionPlannedDate(returnedForRevisionDate, caseNumber)
      }
      val overdueDays = getCalendarOverdueDays(plannedSubmissionDate, actualSubmissionDate)
      val daysForCalculation = overdueDays.filterNot { it in daysToExclude }
      result += ReportRevisionCase(
        caseNumber = caseNumber,
        returnedForRevisionDate = returnedForRevisionDate,
        plannedSubmissionDate = plannedSubmissionDate,
        actualSubmissionDate = actualSubmissionDate,
        remarksCorrected = remarksCorrected,
        overdueDays = overdueDays,
        daysToExclude = overdueDays.filter { it in daysToExclude },
        daysForCalculation = daysForCalculation,
      )
    }
    return result
  }

  private fun getDaysToExclude(daysToExclude: DaysToExcludeDto): List<LocalDate> {
    val daysFromRanges = daysToExclude.dayRanges.flatMap { it.startDate.datesUntil(it.endDate.plusDays(1)).toList() }
    return (daysToExclude.days + daysFromRanges).distinct()
  }

  private fun calculatePenalty(stageAmount: BigDecimal, keyRatePercent: BigDecimal, daysCount: Int): BigDecimal =
    stageAmount.multiply(keyRatePercent).multiply(BigDecimal.valueOf(daysCount.toLong())).divide(PENALTY_DIVISOR, MONEY_SCALE, HALF_UP)

  fun calculateStageCompletionPenalty(request: CalculatePenaltyRequestDto): StageCompletionPenalty {
    val technicalReport = request.technicalReport
    val overdueDays =
      getCalendarOverdueDays(technicalReport.plannedCompletionDate, technicalReport.actualCompletionDate)
    return StageCompletionPenalty(
      plannedCompletionDate = technicalReport.plannedCompletionDate,
      actualCompletionDate = technicalReport.actualCompletionDate,
      overdueDays = overdueDays,
      penalty = calculatePenalty(request.stageAmount, keyRateService.rateOn(request.calculationDate), overdueDays.size),
    )
  }

  private companion object {
    val PENALTY_DIVISOR = BigDecimal("30000")
    const val MONEY_SCALE = 2
  }
}
