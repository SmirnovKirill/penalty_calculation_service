package ru.inno_sc.penaltycalculation.service.service.excel

import org.apache.poi.ss.usermodel.Sheet

@Suppress("MagicNumber")
internal class MerDecisionExcelFormatting(private val styles: ExcelStyles) : AbstractExcelService() {
  fun formatSummarySheet(sheet: Sheet) {
    sheet.setColumnWidths(48, 100)
    formatRows(sheet, styles.reportText)
  }

  fun formatReportSheet(sheet: Sheet) {
    sheet.setColumnWidths(9, 18, 18, 18, 42, 85)
    formatRows(sheet, styles.reportText)
  }

  fun formatFirstAccountingSheet(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>, calculationRows: IntRange) {
    sheet.setColumnWidths(14, 14, 16, 18, 16, 16, 20, 18)
    mergeFirstAccountingSheet(sheet, reportRows, calculationRows)

    sheet.forEach { row -> row.forEach { it.cellStyle = styles.text } }
    formatFirstAccountingHeader(sheet)
    formatReportSections(sheet, reportRows)
    formatPenaltyCalculationSection(sheet, calculationRows.first, calculationRows.last)
    configurePrint(sheet)
  }

  private fun mergeFirstAccountingSheet(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>, calculationRows: IntRange) {
    merge(
      sheet,
      "A1:H1", // Название справки
      "A2:H2", // Дата расчёта
      "A5:H5", // Получатель гранта
    )
    for ((tableRows, summaryRows) in reportRows) {
      mergeReportSection(sheet, tableRows, summaryRows)
    }
    mergePenaltyCalculationSection(sheet, calculationRows.first, calculationRows.last)
  }

  private fun mergeReportSection(sheet: Sheet, tableRows: IntRange, summaryRows: IntRange) {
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

  private fun mergePenaltyCalculationSection(sheet: Sheet, start: Int, total: Int) {
    merge(sheet, "E3:F3", rowOffset = start) // Заголовок суммы неустойки
    for (row in (start + 3) until total step 2) {
      merge(
        sheet,
        "A1:A2", // Номер пункта расчёта
        "B1:B2", // Количество дней просрочки
        "C1:C2", // Сумма дебиторской задолженности
        "D1:D2", // Сумма ключевых ставок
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

  private fun formatFirstAccountingHeader(sheet: Sheet) {
    sheet.styleCells(styles.title, "A1:H1") // Название справки
    sheet.styleCells(styles.documentDate, "A2:H2") // Дата расчёта
    sheet.styleCells(styles.singleLineText, "A3:A4") // Номер и дата договора
    sheet.styleCells(styles.singleLineText, "A5:H5") // Получатель гранта
    sheet.styleCells(styles.singleLineText, "A6") // Этап финансирования
    sheet.styleCells(styles.heading, "A8") // Заголовок расчёта дней просрочки
  }

  private fun formatReportSections(sheet: Sheet, reportRows: List<Pair<IntRange, IntRange>>) {
    for ((tableRows, summaryRows) in reportRows) {
      val start = tableRows.first
      val lastTableRow = tableRows.last - start + 1

      sheet.styleCells(styles.reportName, "A1:H1", startRow = start) // Название отчёта
      sheet.styleCells(styles.tableHeading, "A2:H5", startRow = start) // Шапка таблицы
      sheet.styleCells(styles.table, "A6:H$lastTableRow", startRow = start) // Данные первичной подачи и кейсов
      sheet.styleCells(styles.tableDate, "A6:B$lastTableRow", startRow = start) // Даты первичной подачи
      sheet.styleCells(styles.tableDate, "H6:H$lastTableRow", startRow = start) // Дата согласования отчёта
      if (lastTableRow >= 7) {
        sheet.styleCells(styles.tableDate, "D7:F$lastTableRow", startRow = start) // Даты возврата и подачи доработанного отчёта
      }
      sheet.styleCells(styles.heading, "A1:F1", startRow = summaryRows.first) // Итого дней просрочки
      val lastSummaryRow = summaryRows.last - summaryRows.first + 1
      sheet.styleCells(styles.singleLineText, "A2:H$lastSummaryRow", startRow = summaryRows.first) // Периоды и пояснения
    }
  }

  private fun formatPenaltyCalculationSection(sheet: Sheet, start: Int, total: Int) {
    sheet.styleCells(styles.heading, "A1", startRow = start) // Заголовок расчёта неустойки
    sheet.styleCells(styles.tableHeading, "A3:F3", startRow = start) // Шапка таблицы расчёта
    for (row in (start + 3) until total step 2) {
      sheet.styleCells(styles.table, "A1:B2", startRow = row) // Номер пункта и дни просрочки
      sheet.styleCells(styles.money, "C1:C2", startRow = row) // Сумма дебиторской задолженности
      sheet.styleCells(styles.percent, "D1:D2", startRow = row) // Сумма ключевых ставок
      sheet.styleCells(styles.money, "E1:F2", startRow = row) // Сумма неустойки
    }
    sheet.styleCells(styles.totalText, "A1", startRow = total) // Подпись «ИТОГО»
    sheet.styleCells(styles.tableHeading, "B1", startRow = total) // Общее количество дней просрочки
    sheet.styleCells(styles.totalMoney, "C1", startRow = total) // Сумма дебиторской задолженности в итоговой строке
    sheet.styleCells(styles.totalPercent, "D1", startRow = total) // Сумма ключевых ставок в итоговой строке
    sheet.styleCells(styles.totalMoney, "E1:F1", startRow = total) // Итоговая неустойка в таблице
    sheet.styleCells(styles.moneyWithoutBorder, "G3", startRow = total) // Итоговая неустойка под таблицей
    sheet.styleCells(styles.text, "A4:H4", startRow = total) // Сумма прописью
    sheet.styleCells(styles.text, "A6:H6", startRow = total) // Строка для подписи бухгалтера
  }

  fun formatSecondAccountingSheet(sheet: Sheet) {
    sheet.setColumnWidths(18, 18, 18, 23, 27, 12, 18, 12)
    merge(
      sheet,
      "A1:J1", // Название справки
      "A2:J2", // Дата расчёта
      "A10:B10", // Заголовок плановой и фактической дат завершения работ
      "C10:C11", // Заголовок количества дней просрочки
      "D10:D11", // Заголовок суммы дебиторской задолженности
      "E10:E11", // Заголовок суммы ключевых ставок
      "F10:G11", // Заголовок суммы неустойки
      "F12:G12", // Сумма неустойки
      "A13:B13", // Подпись «Итого»
      "F13:G13", // Итоговая неустойка в таблице
      "A15:F15", // Подпись к сумме под таблицей
      "A16:J16", // Сумма прописью
      "A18:J18", // Строка для подписи главного бухгалтера
    )

    sheet.styleCells(styles.title, "A1:J1") // Название справки
    sheet.styleCells(styles.documentDate, "A2:J2") // Дата расчёта
    sheet.styleCells(styles.singleLineText, "A3:A6") // Реквизиты договора, получатель и этап
    sheet.styleCells(styles.heading, "A8") // Заголовок расчёта неустойки за недостижение результатов этапа

    sheet.styleCells(styles.tableHeading, "A10:G11") // Шапка таблицы
    sheet.styleCells(styles.tableDate, "A12:B12") // Плановая и фактическая даты завершения работ
    sheet.styleCells(styles.table, "C12") // Количество дней просрочки
    sheet.styleCells(styles.money, "D12") // Сумма дебиторской задолженности
    sheet.styleCells(styles.percent, "E12") // Сумма ключевых ставок
    sheet.styleCells(styles.money, "F12:G12") // Сумма неустойки
    sheet.styleCells(styles.tableHeading, "A13:C13") // Подпись «Итого» и количество дней просрочки
    sheet.styleCells(styles.totalMoney, "D13") // Сумма дебиторской задолженности в итоговой строке
    sheet.styleCells(styles.totalPercent, "E13") // Сумма ключевых ставок в итоговой строке
    sheet.styleCells(styles.totalMoney, "F13:G13") // Итоговая неустойка в таблице

    sheet.styleCells(styles.text, "A15:F15") // Подпись к сумме под таблицей
    sheet.styleCells(styles.moneyWithoutBorder, "G15") // Итоговая неустойка под таблицей
    sheet.styleCells(styles.text, "A16:J16") // Сумма прописью
    sheet.styleCells(styles.text, "A18:J18") // Строка для подписи главного бухгалтера
    configurePrint(sheet)
  }

  fun formatKeyRatesSheet(sheet: Sheet) {
    sheet.setColumnWidths(48, 18, 9, 23)
  }
}
