import { fillCalculationDays } from '../calculation-result.js';

export function renderCalculation(calculationResult, caseTemplate, penaltyCalculationResult) {
  calculationResult.querySelector('[data-result-field="stageNumber"]').textContent = penaltyCalculationResult.stageNumber;
  calculationResult.querySelector('[data-result-field="contractNumber"]').textContent = penaltyCalculationResult.contractNumber;
  calculationResult.querySelector('[data-result-field="stageAmount"]').textContent = penaltyCalculationResult.stageAmount;
  calculationResult.querySelector('[data-result-field="calculationDate"]').textContent = penaltyCalculationResult.calculationDate;

  const keyRateTerm = calculationResult.querySelector('[data-key-rate-term]');

  const reportingDelayPanel = calculationResult.querySelector('[data-stage="reportingDelayPenalty"]');
  const reportingDelayPenalty = penaltyCalculationResult.reportingDelayPenalty;
  const initialSubmissionDays = reportingDelayPanel.querySelector('[data-initial-submission-days]');
  initialSubmissionDays.querySelector('[data-result-field="initialSubmissionDaysForCalculation.length"]').textContent = reportingDelayPenalty.initialSubmissionDaysForCalculation.length;
  initialSubmissionDays.querySelector('[data-result-field="initialSubmissionDaysForCalculation"]').textContent = reportingDelayPenalty.initialSubmissionDaysForCalculation.join(', ') || 'нет';

  const caseRows = calculationResult.querySelector('[data-case-rows]');
  caseRows.replaceChildren();
  fillReportRevision(reportingDelayPanel.querySelector('[data-result-report="grantReport"]'), reportingDelayPenalty.grantReport, caseRows, caseTemplate);
  fillReportRevision(reportingDelayPanel.querySelector('[data-result-report="extraBudgetReport"]'), reportingDelayPenalty.extraBudgetReport, caseRows, caseTemplate);
  fillReportRevision(reportingDelayPanel.querySelector('[data-result-report="technicalReport"]'), reportingDelayPenalty.technicalReport, caseRows, caseTemplate);

  const totalDays = reportingDelayPanel.querySelector('[data-reporting-delay-total-days]');
  totalDays.querySelectorAll('[data-result-exclusion-details]').forEach(details => details.hidden = reportingDelayPenalty.totalDaysToExclude.length === 0);
  totalDays.querySelector('[data-result-field="totalOverdueDays.length"]').textContent = reportingDelayPenalty.totalOverdueDays.length;
  totalDays.querySelector('[data-result-field="totalOverdueDays"]').textContent = reportingDelayPenalty.totalOverdueDays.join(', ') || 'нет';
  totalDays.querySelector('[data-result-field="totalDaysToExclude.length"]').textContent = reportingDelayPenalty.totalDaysToExclude.length;
  totalDays.querySelector('[data-result-field="totalDaysToExclude"]').textContent = reportingDelayPenalty.totalDaysToExclude.join(', ') || 'нет';
  totalDays.querySelector('[data-result-field="totalDaysForCalculation.length"]').textContent = reportingDelayPenalty.totalDaysForCalculation.length;
  totalDays.querySelector('[data-result-field="totalDaysForCalculation"]').textContent = reportingDelayPenalty.totalDaysForCalculation.join(', ') || 'нет';
  const reportingDelayFormula = reportingDelayPanel.querySelector('[data-reporting-delay-formula]');
  reportingDelayFormula.querySelector('[data-result-field="stageAmount"]').textContent = penaltyCalculationResult.stageAmount;
  renderKeyRatePeriods(reportingDelayFormula, reportingDelayPenalty.keyRatePeriods, keyRateTerm);
  reportingDelayFormula.querySelector('[data-result-field="penalty"]').textContent = reportingDelayPenalty.penalty;

  const stageCompletionPanel = calculationResult.querySelector('[data-stage="stageCompletionPenalty"]');
  const stageCompletionPenalty = penaltyCalculationResult.stageCompletionPenalty;
  stageCompletionPanel.querySelector('[data-result-field="overdueDays.length"]').textContent = stageCompletionPenalty.overdueDays.length;
  stageCompletionPanel.querySelector('[data-result-field="overdueDays"]').textContent = stageCompletionPenalty.overdueDays.join(', ') || 'нет';
  const stageCompletionFormula = stageCompletionPanel.querySelector('[data-stage-completion-formula]');
  stageCompletionFormula.querySelector('[data-result-field="stageAmount"]').textContent = penaltyCalculationResult.stageAmount;
  renderKeyRatePeriods(stageCompletionFormula, stageCompletionPenalty.keyRatePeriods, keyRateTerm);
  stageCompletionFormula.querySelector('[data-result-field="penalty"]').textContent = stageCompletionPenalty.penalty;

  calculationResult.querySelector('.calculation-summary [data-result-field="totalDaysForCalculation.length"]').textContent = penaltyCalculationResult.totalDaysForCalculation.length;
  calculationResult.querySelector('[data-result-field="reportingDelayPenalty.penalty"]').textContent = reportingDelayPenalty.penalty;
  calculationResult.querySelector('[data-result-field="stageCompletionPenalty.penalty"]').textContent = stageCompletionPenalty.penalty;
  calculationResult.querySelector('[data-result-field="totalPenalty"]').textContent = penaltyCalculationResult.totalPenalty;

  calculationResult.querySelector('details').open = false;
  calculationResult.hidden = false;
}

function renderKeyRatePeriods(formula, keyRatePeriods, termTemplate) {
  const terms = formula.querySelector('[data-result-field="keyRatePeriods"]');
  terms.textContent = keyRatePeriods.length ? '' : '0';
  keyRatePeriods.forEach(({ dayCount, keyRatePercent }, index) => {
    const term = termTemplate.content.cloneNode(true);
    term.querySelector('[data-period-days]').textContent = dayCount;
    term.querySelector('[data-period-rate]').textContent = keyRatePercent;
    if (index > 0) terms.append(' + ');
    terms.append(term);
  });
}

function fillReportRevision(row, reportRevision, caseRows, caseTemplate) {
  const reportName = row.querySelector('[data-result-report-name]').textContent;
  reportRevision.cases.forEach(reportRevisionCase => caseRows.append(renderReportRevisionCaseRow(reportRevisionCase, reportName, caseTemplate)));
  fillCalculationDays(
    row.querySelector('[data-calculation-days]'),
    reportRevision.overdueDays,
    reportRevision.daysToExclude,
    reportRevision.daysForCalculation,
  );
}

function renderReportRevisionCaseRow(reportRevisionCase, reportName, caseTemplate) {
  const row = caseTemplate.content.cloneNode(true);
  row.querySelector('[data-result-field="name"]').textContent = reportName;
  row.querySelector('[data-result-field="caseNumber"]').textContent = reportRevisionCase.caseNumber;
  row.querySelector('[data-result-field="returnedForRevisionDate"]').textContent = reportRevisionCase.returnedForRevisionDate;
  row.querySelector('[data-result-field="plannedSubmissionDate"]').textContent = reportRevisionCase.plannedSubmissionDate;
  row.querySelector('[data-result-field="actualSubmissionDate"]').textContent = reportRevisionCase.actualSubmissionDate;
  row.querySelector('[data-result-remarks-corrected="true"]').hidden = !reportRevisionCase.remarksCorrected;
  row.querySelector('[data-result-remarks-corrected="false"]').hidden = reportRevisionCase.remarksCorrected;
  fillCalculationDays(
    row.querySelector('[data-calculation-days]'),
    reportRevisionCase.overdueDays,
    reportRevisionCase.daysToExclude,
    reportRevisionCase.daysForCalculation,
  );
  return row;
}
