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
import ru.inno_sc.penaltycalculation.api.penalty.request.MerDecisionCalculatePenaltyRequestDto
import ru.inno_sc.penaltycalculation.api.penalty.response.MerDecisionPenaltyCalculationResultDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_FORMATTER
import ru.inno_sc.penaltycalculation.service.converter.toDto
import ru.inno_sc.penaltycalculation.service.domain.calculation.merdecision.MerDecisionExcelPenaltyCalculationResult
import ru.inno_sc.penaltycalculation.service.service.MerDecisionPenaltyCalculationService
import ru.inno_sc.penaltycalculation.service.service.excel.MerDecisionExcelPenaltyCalculationService

@RestController
class MerDecisionReportController(
  private val penaltyCalculationService: MerDecisionPenaltyCalculationService,
  private val excelPenaltyCalculationService: MerDecisionExcelPenaltyCalculationService,
) {
  @PostMapping(Paths.MER_DECISION_CALCULATE_PENALTY)
  fun calculatePenalty(@RequestBody request: MerDecisionCalculatePenaltyRequestDto): MerDecisionPenaltyCalculationResultDto =
    penaltyCalculationService.calculate(request).toDto()

  @PostMapping(Paths.MER_DECISION_EXPORT_PENALTY)
  fun exportPenalty(@RequestBody request: MerDecisionCalculatePenaltyRequestDto): ResponseEntity<ByteArray> {
    val penaltyCalculationResult = penaltyCalculationService.calculate(request)
    val xlsxBytes =
      excelPenaltyCalculationService.generate(MerDecisionExcelPenaltyCalculationResult(penaltyCalculationResult))
    val fileName = "mer-decision_${request.contractNumber}_№${request.stageNumber}_${request.calculationDate.format(DATE_FORMATTER)}.xlsx"
    return ResponseEntity.ok()
      .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
      .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName, UTF_8).build().toString())
      .body(xlsxBytes)
  }
}
