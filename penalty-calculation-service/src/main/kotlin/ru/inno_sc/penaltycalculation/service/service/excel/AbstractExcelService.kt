package ru.inno_sc.penaltycalculation.service.service.excel

import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.PrintSetup
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.util.DateUtils

abstract class AbstractExcelService {
  protected fun Sheet.writeStyledRow(style: CellStyle, vararg values: String) {
    writeRow(*values).forEach { it.cellStyle = style }
  }

  protected fun Sheet.writeRow(vararg values: Any): Row = createRow(physicalNumberOfRows).also { row ->
    values.forEachIndexed { index, value ->
      val cell = row.createCell(index)
      when (value) {
        is String -> cell.setCellValue(value)

        is LocalDate -> cell.setCellValue(value)

        is Int -> cell.setCellValue(value.toDouble())

        // Excel хранит не более 15 значащих цифр. Большие числа записываем текстом.
        is BigDecimal -> if (value.stripTrailingZeros().precision() <= MAX_EXCEL_PRECISION) {
          cell.setCellValue(value.toDouble())
        } else {
          cell.setCellValue(value.toPlainString())
        }

        else -> error("Неподдерживаемый тип значения Excel: ${value::class.simpleName}")
      }
    }
  }

  protected fun Sheet.writeDelayDays(
    headingStyle: CellStyle,
    overdueDays: List<LocalDate>,
    daysToExclude: List<LocalDate>,
    daysForCalculation: List<LocalDate>,
    label: String,
  ) {
    delayDayRows(overdueDays, daysToExclude, daysForCalculation, label).forEach { (rowLabel, dates) ->
      val row = writeRow(rowLabel, dates)
      row.getCell(0).cellStyle = headingStyle
    }
  }

  protected fun delayDayRows(
    overdueDays: List<LocalDate>,
    daysToExclude: List<LocalDate>,
    daysForCalculation: List<LocalDate>,
    label: String
  ): List<Pair<String, String>> = buildList {
    if (daysToExclude.isNotEmpty()) {
      add("Исходные дни просрочки (${overdueDays.size})" to formatPeriods(overdueDays))
      add("Исключены из расчёта (${daysToExclude.size})" to formatPeriods(daysToExclude))
    }
    add("$label (${daysForCalculation.size})" to formatPeriods(daysForCalculation).ifEmpty { "нет" })
  }

  protected fun formatPeriods(days: List<LocalDate>, withCount: Boolean = false): String =
    DateUtils.getConsecutivePeriods(days).joinToString(", ") { (start, end) ->
      formatPeriod(start, end, withCount)
    }

  protected fun formatPeriod(start: LocalDate, end: LocalDate, withCount: Boolean): String {
    val startText = start.format(DATE_FORMATTER)
    val dates = if (start == end) startText else "$startText-${end.format(DATE_FORMATTER)}"
    if (!withCount) return dates

    val count = ChronoUnit.DAYS.between(start, end).toInt() + 1
    return "$dates - $count ${daysUnit(count)}"
  }

  @Suppress("MagicNumber")
  protected fun daysUnit(number: Int): String = when {
    number % 100 in 11..14 -> "дней"
    number % 10 == 1 -> "день"
    number % 10 in 2..4 -> "дня"
    else -> "дней"
  }

  protected fun Sheet.setColumnWidths(vararg widths: Int) {
    widths.forEachIndexed { index, width -> setColumnWidth(index, width * COLUMN_WIDTH_UNIT) }
  }

  protected fun formatRows(sheet: Sheet, style: CellStyle) {
    for (row in sheet) {
      for (cell in row) {
        if (cell.cellStyle.index.toInt() == 0) cell.cellStyle = style
      }
    }
  }

  protected fun merge(sheet: Sheet, vararg ranges: String, rowOffset: Int = 0) {
    ranges.forEach { range ->
      val region = CellRangeAddress.valueOf(range).apply {
        firstRow += rowOffset
        lastRow += rowOffset
      }
      if (region.numberOfCells > 1) sheet.addMergedRegion(region)
    }
  }

  protected fun Sheet.styleCells(style: CellStyle, vararg ranges: String, startRow: Int = 0) {
    for (range in ranges) {
      val region = CellRangeAddress.valueOf(range)
      for (index in region.firstRow..region.lastRow) {
        val row = getRow(startRow + index)
        for (column in region.firstColumn..region.lastColumn) {
          (row.getCell(column) ?: row.createCell(column)).cellStyle = style
        }
      }
    }
  }

  protected fun configurePrint(sheet: Sheet) {
    sheet.fitToPage = true
    sheet.printSetup.apply {
      paperSize = PrintSetup.LETTER_PAPERSIZE
      fitWidth = 1
      fitHeight = 0
    }
    val first = sheet.first()
    val workbook = sheet.workbook
    workbook.setPrintArea(workbook.getSheetIndex(sheet), first.firstCellNum.toInt(), first.lastCellNum - 1, first.rowNum, sheet.lastRowNum)
  }

  protected fun XSSFWorkbook.toByteArray(): ByteArray = ByteArrayOutputStream().use { output ->
    write(output)
    output.toByteArray()
  }

  private companion object {
    const val MAX_EXCEL_PRECISION = 15
    const val COLUMN_WIDTH_UNIT = 256
  }
}
