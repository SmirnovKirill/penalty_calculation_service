package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP
import java.time.LocalDate

class MerDecisionExcelPenaltyCalculationResult(val calculationResult: MerDecisionPenaltyCalculationResult) {
  private val reportsByType = calculationResult.reportingDelayPenalty.reportsByType

  // 2 важные особенности:
  // 1. Дни берутся не только по исправлениям но еще учитывается и изначальная подача.
  // 2. Не учитываются дни засчитанные в предыдущих отчетах.
  private val reportByIncludedDay = buildMap {
    for (reportType in listOf(MerDecisionReportType.GRANT, MerDecisionReportType.EXTRA_BUDGET, MerDecisionReportType.TECHNICAL)) {
      for (day in reportsByType.getValue(reportType).totalDaysForCalculation) putIfAbsent(day, reportType)
    }
  }

  fun includedDaysForReport(reportType: MerDecisionReportType): List<LocalDate> = reportByIncludedDay
    .filterValues { it == reportType }
    .keys
    .sorted()

  fun previouslyIncludedDaysByReport(reportType: MerDecisionReportType): Map<MerDecisionReportType, List<LocalDate>> {
    val overdueDays = reportsByType.getValue(reportType).totalDaysForCalculation
    return listOf(MerDecisionReportType.GRANT, MerDecisionReportType.EXTRA_BUDGET, MerDecisionReportType.TECHNICAL)
      .takeWhile { it != reportType }
      .associateWith { previousReport -> overdueDays.filter { reportByIncludedDay[it] == previousReport } }
      .filterValues { it.isNotEmpty() }
  }

  fun referencePenaltyForReport(reportType: MerDecisionReportType): BigDecimal {
    val keyRateFractionSum = keyRatePercentSumForReport(reportType).movePointLeft(2)
    return calculationResult.stageAmount.multiply(keyRateFractionSum).divide(PENALTY_DIVISOR, MONEY_SCALE, HALF_UP)
  }

  private fun keyRatePercentSumForReport(reportType: MerDecisionReportType): BigDecimal =
    includedDaysForReport(reportType).sumOf(calculationResult.reportingDelayPenalty.keyRatesByDay::getValue)

  private companion object {
    val PENALTY_DIVISOR = BigDecimal("300")
    const val MONEY_SCALE = 2
  }
}
