package ru.inno_sc.penaltycalculation.service.config

import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import ru.inno_sc.penaltycalculation.service.controller.CatalogController
import ru.inno_sc.penaltycalculation.service.controller.MerDecisionReportController
import ru.inno_sc.penaltycalculation.service.controller.Pp392ReportController
import ru.inno_sc.penaltycalculation.service.controller.ReportExceptionHandler
import ru.inno_sc.penaltycalculation.service.controller.ReportRevisionPlannedDateController

@Configuration
@Import(
  ReportExceptionHandler::class,
  Pp392ReportController::class,
  MerDecisionReportController::class,
  ReportRevisionPlannedDateController::class,
  CatalogController::class,
)
class ControllerConfig
