package ru.inno_sc.penaltycalculation.service.service.excel

import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.PrintSetup
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFWorkbook

@Suppress("MagicNumber")
internal class ExcelAccountingStyles(private val workbook: XSSFWorkbook) {
  private companion object {
    const val DATE_FORMAT = "dd.mm.yyyy"
    const val PERCENT_FORMAT = "0.00%"
    const val MONEY_FORMAT = "#,##0.00;-#,##0.00"
  }

  private val boldFont = workbook.createFont().apply { bold = true }
  private val text = style()
  private val heading = style(bold = true).apply { wrapText = false }
  private val singleLineText = copy(text).apply { wrapText = false }
  private val title = style(bold = true).apply { alignment = HorizontalAlignment.CENTER }
  private val documentDate = copy(singleLineText, DATE_FORMAT).apply { alignment = HorizontalAlignment.RIGHT }
  private val table = style(BorderStyle.THIN)
  private val tableHeading = style(BorderStyle.THIN, bold = true)
  private val tableDate = copy(table, DATE_FORMAT)
  private val money = moneyStyle(table)
  private val percent = copy(table, PERCENT_FORMAT)
  private val totalMoney = moneyStyle(tableHeading)
  private val totalPercent = copy(tableHeading, PERCENT_FORMAT)
  private val moneyWithoutBorder = moneyStyle(heading)

  private fun style(border: BorderStyle = BorderStyle.NONE, bold: Boolean = false): CellStyle = workbook.createCellStyle().apply {
    if (bold) setFont(boldFont)
    verticalAlignment = VerticalAlignment.CENTER
    alignment = if (border == BorderStyle.NONE) HorizontalAlignment.LEFT else HorizontalAlignment.CENTER
    wrapText = true
    borderLeft = border
    borderRight = border
    borderTop = border
    borderBottom = border
  }

  private fun copy(base: CellStyle, format: String = base.dataFormatString): CellStyle = workbook.createCellStyle().apply {
    cloneStyleFrom(base)
    dataFormat = workbook.createDataFormat().getFormat(format)
  }

  private fun moneyStyle(base: CellStyle): CellStyle = copy(base, MONEY_FORMAT).apply {
    alignment = HorizontalAlignment.RIGHT
    wrapText = false
    shrinkToFit = true
  }

  fun formatFirstSheet(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>, calculationRows: IntRange) {
    sheet.setColumnWidths(14, 14, 16, 18, 16, 16, 20, 18)
    mergeSheet(sheet, reportRows, calculationRows)

    sheet.forEach { row -> row.forEach { it.cellStyle = text } }
    formatFirstHeader(sheet)
    formatReports(sheet, reportRows)
    formatCalculation(sheet, calculationRows.first, calculationRows.last)
    configurePrint(sheet)
  }

  private fun mergeSheet(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>, calculationRows: IntRange) {
    merge(
      sheet,
      "A1:H1", // Название справки
      "A2:H2", // Дата расчёта
      "A5:H5", // Получатель гранта
    )
    for ((tableRows, summaryRows) in reportRows) {
      mergeReport(sheet, tableRows, summaryRows)
    }
    mergeCalculation(sheet, calculationRows.first, calculationRows.last)
  }

  private fun merge(sheet: Sheet, vararg ranges: String, rowOffset: Int = 0) {
    ranges.forEach { range ->
      val region = CellRangeAddress.valueOf(range).apply {
        firstRow += rowOffset
        lastRow += rowOffset
      }
      if (region.numberOfCells > 1) sheet.addMergedRegion(region)
    }
  }

  private fun mergeReport(sheet: Sheet, tableRows: IntRange, summaryRows: IntRange) {
    val last = tableRows.last - tableRows.first + 1
    merge(
      sheet,
      "A1:H1", // Название отчёта
      "A2:B3", // Заголовок дат завершения этапа и подачи отчётности
      "C2:F3", // Заголовок блока отработки замечаний
      "G2:G5", // Заголовок количества дней просрочки
      "H2:H5", // Заголовок даты согласования
      "A4:A5", // Заголовок плановой даты первичной подачи
      "B4:B5", // Заголовок фактической даты первичной подачи
      "C4:C5", // Заголовок номера кейса
      "D4:D5", // Заголовок даты возврата на доработку
      "E4:F4", // Заголовок дат подачи доработанного отчёта
      "A6:A$last", // Плановая дата первичной подачи
      "B6:B$last", // Фактическая дата первичной подачи
      "H6:H$last", // Дата согласования отчёта
      rowOffset = tableRows.first,
    )
    merge(sheet, "A1:D1", rowOffset = summaryRows.first) // Подпись к итогу дней просрочки
    for (row in (summaryRows.first + 1)..summaryRows.last) {
      merge(sheet, "A1:H1", rowOffset = row) // Число учтённых дней, период или пояснение
    }
  }

  private fun mergeCalculation(sheet: Sheet, start: Int, total: Int) {
    merge(sheet, "E3:F3", rowOffset = start) // Заголовок суммы неустойки
    for (row in (start + 3) until total step 2) {
      merge(
        sheet,
        "A1:A2", // Номер пункта расчёта
        "B1:B2", // Количество дней просрочки
        "C1:C2", // Сумма этапа
        "D1:D2", // Ключевая ставка
        "E1:F2", // Сумма неустойки
        rowOffset = row,
      )
    }
    merge(
      sheet,
      "E1:F1", // Итоговая неустойка в таблице
      "A3:F3", // Подпись к сумме под таблицей
      "A4:H4", // Сумма прописью
      "A6:C6", // Должность бухгалтера
      "F6:H6", // Пустое поле справа от должности
      rowOffset = total,
    )
  }

  private fun formatFirstHeader(sheet: Sheet) {
    sheet.styleCells(title, "A1:H1") // Название справки
    sheet.styleCells(documentDate, "A2:H2") // Дата расчёта
    sheet.styleCells(singleLineText, "A3:A4") // Номер и дата договора
    sheet.styleCells(singleLineText, "A5:H5") // Получатель гранта
    sheet.styleCells(singleLineText, "A6") // Этап финансирования
    sheet.styleCells(heading, "A8") // Заголовок расчёта дней просрочки
  }

  private fun Sheet.styleCells(style: CellStyle, vararg ranges: String, startRow: Int = 0) {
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

  private fun formatReports(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>) {
    val reportName = copy(text).apply { borderBottom = BorderStyle.THIN }

    for ((tableRows, summaryRows) in reportRows) {
      val start = tableRows.first
      val lastTableRow = tableRows.last - start + 1

      sheet.styleCells(reportName, "A1:H1", startRow = start) // Название отчёта
      sheet.styleCells(tableHeading, "A2:H5", startRow = start) // Шапка таблицы
      sheet.styleCells(table, "A6:H$lastTableRow", startRow = start) // Данные первичной подачи и кейсов
      sheet.styleCells(tableDate, "A6:B$lastTableRow", startRow = start) // Даты первичной подачи
      sheet.styleCells(tableDate, "H6:H$lastTableRow", startRow = start) // Дата согласования отчёта
      if (lastTableRow >= 7) {
        sheet.styleCells(tableDate, "D7:F$lastTableRow", startRow = start) // Даты возврата и подачи доработанного отчёта
      }
      sheet.styleCells(heading, "A1:F1", startRow = summaryRows.first) // Итого дней просрочки
      val lastSummaryRow = summaryRows.last - summaryRows.first + 1
      sheet.styleCells(singleLineText, "A2:H$lastSummaryRow", startRow = summaryRows.first) // Периоды и пояснения
    }
  }

  private fun formatCalculation(sheet: Sheet, start: Int, total: Int) {
    sheet.styleCells(heading, "A1", startRow = start) // Заголовок расчёта неустойки
    sheet.styleCells(tableHeading, "A3:F3", startRow = start) // Шапка таблицы расчёта
    for (row in (start + 3) until total step 2) {
      sheet.styleCells(table, "A1:B2", startRow = row) // Номер пункта и дни просрочки
      sheet.styleCells(money, "C1:C2", startRow = row) // Сумма этапа
      sheet.styleCells(percent, "D1:D2", startRow = row) // Ключевая ставка
      sheet.styleCells(money, "E1:F2", startRow = row) // Сумма неустойки
    }
    val totalText = copy(tableHeading).apply { alignment = HorizontalAlignment.LEFT }
    sheet.styleCells(totalText, "A1", startRow = total) // Подпись «ИТОГО»
    sheet.styleCells(tableHeading, "B1", startRow = total) // Общее количество дней просрочки
    sheet.styleCells(totalMoney, "C1", startRow = total) // Сумма этапа в итоговой строке
    sheet.styleCells(totalPercent, "D1", startRow = total) // Ключевая ставка в итоговой строке
    sheet.styleCells(totalMoney, "E1:F1", startRow = total) // Итоговая неустойка в таблице
    sheet.styleCells(moneyWithoutBorder, "G3", startRow = total) // Итоговая неустойка под таблицей
    sheet.styleCells(text, "A4:H4", startRow = total) // Сумма прописью
    sheet.styleCells(text, "A6:H6", startRow = total) // Строка для подписи бухгалтера
  }

  private fun configurePrint(sheet: Sheet) {
    sheet.fitToPage = true
    sheet.printSetup.apply {
      paperSize = PrintSetup.LETTER_PAPERSIZE
      fitWidth = 1
      fitHeight = 0
    }
    val first = sheet.first()
    workbook.setPrintArea(workbook.getSheetIndex(sheet), first.firstCellNum.toInt(), first.lastCellNum - 1, first.rowNum, sheet.lastRowNum)
  }

  fun formatSecondSheet(sheet: Sheet) {
    sheet.setColumnWidths(18, 18, 18, 14, 27, 12, 18, 12)
    merge(
      sheet,
      "A1:J1", // Название справки
      "A2:J2", // Дата расчёта
      "A10:B10", // Заголовок плановой и фактической дат завершения работ
      "C10:C11", // Заголовок количества дней просрочки
      "D10:D11", // Заголовок суммы дебиторской задолженности
      "E10:E11", // Заголовок ключевой ставки
      "F10:G11", // Заголовок суммы неустойки
      "F12:G12", // Сумма неустойки
      "A13:B13", // Подпись «Итого»
      "F13:G13", // Итоговая неустойка в таблице
      "A15:F15", // Подпись к сумме под таблицей
      "A16:J16", // Сумма прописью
      "A18:J18", // Строка для подписи главного бухгалтера
    )

    sheet.styleCells(title, "A1:J1") // Название справки
    sheet.styleCells(documentDate, "A2:J2") // Дата расчёта
    sheet.styleCells(singleLineText, "A3:A6") // Реквизиты договора, получатель и этап
    sheet.styleCells(heading, "A8") // Заголовок расчёта неустойки за недостижение результатов этапа

    sheet.styleCells(tableHeading, "A10:G11") // Шапка таблицы
    sheet.styleCells(tableDate, "A12:B12") // Плановая и фактическая даты завершения работ
    sheet.styleCells(table, "C12") // Количество дней просрочки
    sheet.styleCells(money, "D12") // Сумма дебиторской задолженности
    sheet.styleCells(percent, "E12") // Ключевая ставка
    sheet.styleCells(money, "F12:G12") // Сумма неустойки
    sheet.styleCells(tableHeading, "A13:C13") // Подпись «Итого» и количество дней просрочки
    sheet.styleCells(totalMoney, "D13") // Сумма дебиторской задолженности в итоговой строке
    sheet.styleCells(totalPercent, "E13") // Ключевая ставка в итоговой строке
    sheet.styleCells(totalMoney, "F13:G13") // Итоговая неустойка в таблице

    sheet.styleCells(text, "A15:F15") // Подпись к сумме под таблицей
    sheet.styleCells(moneyWithoutBorder, "G15") // Итоговая неустойка под таблицей
    sheet.styleCells(text, "A16:J16") // Сумма прописью
    sheet.styleCells(text, "A18:J18") // Строка для подписи главного бухгалтера
    configurePrint(sheet)
  }
}
