package ru.inno_sc.penaltycalculation.service.service.excel

import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.xssf.usermodel.XSSFWorkbook

@Suppress("MagicNumber")
internal class ExcelReportStyles(workbook: XSSFWorkbook) {
  private val text: CellStyle = workbook.createCellStyle().apply {
    wrapText = true
    verticalAlignment = VerticalAlignment.TOP
  }
  private val heading: CellStyle = workbook.createCellStyle().apply {
    cloneStyleFrom(text)
    setFont(workbook.createFont().apply { bold = true })
  }

  fun formatSummarySheet(sheet: Sheet) {
    sheet.setColumnWidths(48, 100)
    formatRows(sheet)
  }

  private fun formatRows(sheet: Sheet) {
    for (row in sheet) {
      for (cell in row) {
        if (cell.cellStyle.index.toInt() == 0) cell.cellStyle = text
      }
    }
  }

  fun formatReportSheet(sheet: Sheet) {
    sheet.setColumnWidths(9, 18, 18, 18, 42, 85)
    formatRows(sheet)
  }

  fun formatHeading(row: Row) {
    row.forEach { it.cellStyle = heading }
  }

  fun formatHeadingCell(cell: Cell) {
    cell.cellStyle = heading
  }
}

private const val COLUMN_WIDTH_UNIT = 256

internal fun Sheet.setColumnWidths(vararg widths: Int) {
  widths.forEachIndexed { index, width -> setColumnWidth(index, width * COLUMN_WIDTH_UNIT) }
}
