package ru.inno_sc.penaltycalculation.service.service

import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP
import java.time.Clock
import java.time.LocalDate
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.request.ReportCaseDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportInfo
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionReportingDelayPenalty
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionStageCompletionPenalty
import ru.inno_sc.penaltycalculation.service.validation.MerDecisionPenaltyCalculationValidator

class MerDecisionPenaltyCalculationService(
  reportRevisionPlannedDateService: ReportRevisionPlannedDateService,
  private val keyRateService: KeyRateService,
  private val validator: MerDecisionPenaltyCalculationValidator,
  private val clock: Clock,
) : AbstractPenaltyCalculationService(reportRevisionPlannedDateService) {
  fun calculate(request: MerDecisionCalculatePenaltyRequestDto): MerDecisionPenaltyCalculationResult {
    validator.validate(request, LocalDate.now(clock))
    val reportingDelayPenalty = calculateReportingDelayPenalty(request)
    val stageCompletionPenalty = calculateStageCompletionPenalty(request)
    val totalDaysForCalculation = reportingDelayPenalty.totalDaysForCalculation + stageCompletionPenalty.overdueDays

    return MerDecisionPenaltyCalculationResult(
      contractNumber = request.contractNumber,
      calculationDate = request.calculationDate,
      stageAmount = request.stageAmount,
      reportingDelayPenalty = reportingDelayPenalty,
      stageCompletionPenalty = stageCompletionPenalty,
      stageNumber = request.stageNumber,
      totalDaysForCalculation = totalDaysForCalculation,
      totalPenalty = reportingDelayPenalty.penalty + stageCompletionPenalty.penalty,
    )
  }

  fun calculateReportingDelayPenalty(request: MerDecisionCalculatePenaltyRequestDto): MerDecisionReportingDelayPenalty {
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
    val keyRatePercentByDay = totalDaysForCalculation.associateWith(keyRateService::rateOn)
    return MerDecisionReportingDelayPenalty(
      reportPlannedSubmissionDate = request.reportPlannedSubmissionDate,
      reportActualSubmissionDate = request.reportActualSubmissionDate,
      initialSubmissionDaysForCalculation = initialSubmissionDaysForCalculation,
      grantReport = grantReport,
      extraBudgetReport = extraBudgetReport,
      technicalReport = technicalReport,
      totalOverdueDays = totalOverdueDays,
      totalDaysToExclude = totalDaysToExclude,
      totalDaysForCalculation = totalDaysForCalculation,
      keyRatesByDay = keyRatePercentByDay,
      penalty = calculatePenalty(request.stageAmount, keyRatePercentByDay),
      totalOverdueDaysRevisionsOnly = totalOverdueDaysRevisionsOnly,
      totalDaysToExcludeRevisionsOnly = totalOverdueDaysRevisionsOnly - totalDaysForCalculationRevisionsOnly.toSet(),
      totalDaysForCalculationRevisionsOnly = totalDaysForCalculationRevisionsOnly,
    )
  }

  private fun getReportInfo(
    reportApprovalDate: LocalDate,
    cases: List<ReportCaseDto>,
    daysToExclude: Set<LocalDate>,
    initialSubmissionDaysForCalculation: List<LocalDate>,
  ): MerDecisionReportInfo {
    val reportRevisionCases = calculateReportRevisionCase(cases, daysToExclude)
    val overdueDaysRevisionsOnly = reportRevisionCases.flatMap { it.overdueDays }.distinct().sorted()
    val daysForCalculationRevisionsOnly = reportRevisionCases.flatMap { it.daysForCalculation }.distinct().sorted()
    val totalOverdueDays = (initialSubmissionDaysForCalculation + overdueDaysRevisionsOnly).distinct().sorted()
    val totalDaysForCalculation = (initialSubmissionDaysForCalculation + daysForCalculationRevisionsOnly).distinct().sorted()
    return MerDecisionReportInfo(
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

  private fun calculatePenalty(stageAmount: BigDecimal, keyRatePercentByDay: Map<LocalDate, BigDecimal>): BigDecimal {
    val keyRatePercentSum = keyRatePercentByDay.values.sumOf { it }
    val keyRateFractionSum = keyRatePercentSum.movePointLeft(2)
    return stageAmount.multiply(keyRateFractionSum).divide(PENALTY_DIVISOR, MONEY_SCALE, HALF_UP)
  }

  fun calculateStageCompletionPenalty(request: MerDecisionCalculatePenaltyRequestDto): MerDecisionStageCompletionPenalty {
    val technicalReport = request.technicalReport
    val overdueDays =
      getCalendarOverdueDays(technicalReport.plannedCompletionDate, technicalReport.actualCompletionDate)
    val keyRatePercentByDay = overdueDays.associateWith(keyRateService::rateOn)
    return MerDecisionStageCompletionPenalty(
      plannedCompletionDate = technicalReport.plannedCompletionDate,
      actualCompletionDate = technicalReport.actualCompletionDate,
      overdueDays = overdueDays,
      keyRatesByDay = keyRatePercentByDay,
      penalty = calculatePenalty(request.stageAmount, keyRatePercentByDay),
    )
  }
}
