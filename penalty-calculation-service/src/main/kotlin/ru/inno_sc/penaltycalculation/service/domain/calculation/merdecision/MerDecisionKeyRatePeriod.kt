package ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision

import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import ru.inno_sc.penaltycalculation.service.util.DateUtils

internal data class MerDecisionKeyRatePeriod(
  val startDate: LocalDate,
  val endDate: LocalDate,
  val keyRatePercent: BigDecimal,
) {
  val dayCount: Int
    get() = DAYS.between(startDate, endDate).toInt() + 1
}

internal fun Map<LocalDate, BigDecimal>.toKeyRatePeriods(): List<MerDecisionKeyRatePeriod> =
  entries.groupBy({ it.value.stripTrailingZeros() }, { it.key })
    .flatMap { (keyRatePercent, days) ->
      DateUtils.getConsecutivePeriods(days.sorted()).map { (start, end) ->
        MerDecisionKeyRatePeriod(start, end, keyRatePercent)
      }
    }
    .sortedBy { it.startDate }
