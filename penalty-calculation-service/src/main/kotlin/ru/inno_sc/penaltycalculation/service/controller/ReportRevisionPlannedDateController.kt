package ru.inno_sc.penaltycalculation.service.controller

import java.time.LocalDate
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.inno_sc.penaltycalculation.api.Paths
import ru.inno_sc.penaltycalculation.api.reportrevision.ReportRevisionPlannedDateResponseDto
import ru.inno_sc.penaltycalculation.service.config.CommonConfig.Companion.DATE_PATTERN
import ru.inno_sc.penaltycalculation.service.service.ReportRevisionPlannedDateService

@RestController
class ReportRevisionPlannedDateController(private val reportRevisionPlannedDateService: ReportRevisionPlannedDateService) {
  @GetMapping(Paths.REPORT_REVISION_PLANNED_DATE)
  fun reportRevisionPlannedDate(
    @RequestParam("caseNumber") caseNumber: Int,
    @RequestParam("returnedForRevisionDate") @DateTimeFormat(pattern = DATE_PATTERN) returnedForRevisionDate: LocalDate,
  ): ReportRevisionPlannedDateResponseDto = ReportRevisionPlannedDateResponseDto(
    reportRevisionPlannedDateService.getReportRevisionPlannedDate(returnedForRevisionDate, caseNumber)
  )
}
