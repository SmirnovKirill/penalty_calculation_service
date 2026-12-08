package ru.inno_sc.penaltycalculation.service.util

import java.math.BigDecimal

internal fun formatPlainDecimal(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()
