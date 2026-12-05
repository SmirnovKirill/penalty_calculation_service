package ru.inno_sc.penaltycalculation.service.controller

import java.nio.charset.StandardCharsets.UTF_8
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import ru.inno_sc.penaltycalculation.api.Paths
import ru.inno_sc.penaltycalculation.api.penalty.request.Pp392CalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.response.Pp392PenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.converter.toDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.pp392.Pp392ExcelPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.service.Pp392PenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.service.excel.Pp392ExcelPenaltyCalculationService

@RestController
class Pp392ReportController(
  private val penaltyCalculationService: Pp392PenaltyCalculationService,
  private val excelPenaltyCalculationService: Pp392ExcelPenaltyCalculationService,
) {
  @PostMapping(Paths.PP392_CALCULATE_PENALTY)
  fun calculatePenalty(@RequestBody request: Pp392CalculatePenaltyRequestDto): Pp392PenaltyCalculationResultDto =
    penaltyCalculationService.calculate(request).toDto()

  @PostMapping(Paths.PP392_EXPORT_PENALTY)
  fun exportPenalty(@RequestBody request: Pp392CalculatePenaltyRequestDto): ResponseEntity<ByteArray> {
    val penaltyCalculationResult = penaltyCalculationService.calculate(request)
    val xlsxBytes =
      excelPenaltyCalculationService.generate(Pp392ExcelPenaltyCalculationResult(penaltyCalculationResult))
    val fileName = "${request.contractNumber}_№${request.stageNumber}_${request.calculationDate.format(DATE_FORMATTER)}.xlsx"
    return ResponseEntity.ok()
      .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
      .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName, UTF_8).build().toString())
      .body(xlsxBytes)
  }
}
