package ru.inno_sc.penaltycalculation.service.domain.calculation

import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP
import java.time.LocalDate

class ExcelPenaltyCalculationResult(val calculationResult: PenaltyCalculationResult) {
  private val reportsByType = calculationResult.reportingDelayPenalty.reportsByType
  val keyRateFraction: BigDecimal = calculationResult.keyRatePercent.movePointLeft(2)

  // 2 важные особенности:
  // 1. Дни берутся не только по исправлениям но еще учитывается и изначальная подача.
  // 2. Не учитываются дни засчитанные в предыдущих отчетах.
  private val reportByIncludedDay = buildMap {
    for (reportType in listOf(ReportType.GRANT, ReportType.EXTRA_BUDGET, ReportType.TECHNICAL)) {
      for (day in reportsByType.getValue(reportType).totalDaysForCalculation) putIfAbsent(day, reportType)
    }
  }

  fun includedDaysForReport(reportType: ReportType): List<LocalDate> = reportByIncludedDay
    .filterValues { it == reportType }
    .keys
    .sorted()

  fun previouslyIncludedDaysByReport(reportType: ReportType): Map<ReportType, List<LocalDate>> {
    val overdueDays = reportsByType.getValue(reportType).totalDaysForCalculation
    return listOf(ReportType.GRANT, ReportType.EXTRA_BUDGET, ReportType.TECHNICAL)
      .takeWhile { it != reportType }
      .associateWith { previousReport -> overdueDays.filter { reportByIncludedDay[it] == previousReport } }
      .filterValues { it.isNotEmpty() }
  }

  fun referencePenaltyForReport(reportType: ReportType): BigDecimal {
    val days = includedDaysForReport(reportType).size
    return calculationResult.stageAmount
      .multiply(keyRateFraction)
      .multiply(BigDecimal.valueOf(days.toLong()))
      .divide(PENALTY_DIVISOR, MONEY_SCALE, HALF_UP)
  }

  private companion object {
    val PENALTY_DIVISOR = BigDecimal("300")
    const val MONEY_SCALE = 2
  }
}
