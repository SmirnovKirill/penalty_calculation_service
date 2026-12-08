import { hideCalculationCat, showCalculationCat } from '../cats/cats.js';
import { bindReportTabs, downloadFile, downloadXlsx, loadFormTemplates, postRequest, readJsonFile, showResult, updateReportRevisionPlannedDates } from '../calculation-ui.js';
import { calendarDaysBetween, dateError, formatAmount, formatDate, isCompleteAmount, parseDate, today, validateDateOrder } from '../form-validation.js';
import { bindDaysToExclude, bindReportCases, fillDaysToExclude, fillReportCases, resetReportRows, validateDaysToExclude, validateReportCases } from '../report-fields.js';
import { checkRequestData, CONTRACT_NUMBER_PREFIX, getRequestData } from './mer-decision-request.js';
import { renderCalculation } from './mer-decision-result.js';

const modeRoot = document.querySelector('#mer-decision-mode');
loadFormTemplates(modeRoot);

const reportForm = modeRoot.querySelector('#mer-decision-reports-form');
const stageNumber = reportForm.querySelector('[name="stageNumber"]');
const contractNumber = reportForm.querySelector('[name="contractNumber"]');
const stageAmount = reportForm.querySelector('[name="stageAmount"]');
const reportPlannedSubmissionDate = reportForm.querySelector('[name="reportPlannedSubmissionDate"]');
const reportActualSubmissionDate = reportForm.querySelector('[name="reportActualSubmissionDate"]');
const tabs = [...modeRoot.querySelectorAll('.tabs button')];
const grantReport = modeRoot.querySelector('#mer-decision-grant-report');
const extraBudgetReport = modeRoot.querySelector('#mer-decision-extra-budget-report');
const technicalReport = modeRoot.querySelector('#mer-decision-technical-report');
const plannedCompletionDate = technicalReport.querySelector('[name="plannedCompletionDate"]');
const actualCompletionDate = technicalReport.querySelector('[name="actualCompletionDate"]');
const reportPanels = [grantReport, extraBudgetReport, technicalReport];
const dayToExcludeTemplate = modeRoot.querySelector('#mer-decision-day-to-exclude-template');
const dayRangeToExcludeTemplate = modeRoot.querySelector('#mer-decision-day-range-to-exclude-template');
const plannedDateHint = grantReport.querySelector('[data-form-field="plannedSubmissionDate"]').textContent;
const calculationDate = reportForm.querySelector('[name="calculationDate"]');
const submit = modeRoot.querySelector('#mer-decision-submit-report');
const result = modeRoot.querySelector('#mer-decision-result');
const calculationResult = modeRoot.querySelector('#mer-decision-calculation-result');

document.addEventListener('catalog-changed', ({ detail }) => {
  calculationResult.hidden = true;
  showResult(result);
  if (detail === 'WORKDAY_CALENDAR') reportPanels.forEach(updatePanelPlannedDates);
});

calculationDate.value = today();
bindReportTabs(tabs, reportPanels);

reportForm.addEventListener('input', ({ target }) => {
  if (!target.matches('input')) return;
  if (target === stageNumber) target.value = target.value.replace(/\D/g, '');
  if (target === contractNumber) formatContractNumber(target);
  if (target === stageAmount) formatAmount(target, 17);
  if (target.matches('[data-date]')) {
    formatDate(target);
    if (target.matches('[data-form-field="returnedForRevisionDate"]')) {
      updatePanelPlannedDates(target.closest('[data-report]'));
    }
  }
  validateForm();
});

function formatContractNumber(input) {
  const suffix = input.value.replace(/^70-20(?=\d{2}-)/, '');
  const digits = suffix.replace(/\D/g, '').slice(0, 8);
  const formatted = digits.replace(/^(\d{2})(\d)/, '$1-$2');
  if (input.value === formatted) return;

  const digitsBeforeCaret = suffix.slice(0, input.selectionStart).replace(/\D/g, '').length;
  const caret = digitsBeforeCaret + (digitsBeforeCaret > 2 ? 1 : 0);
  input.value = formatted;
  input.setSelectionRange(caret, caret);
}

for (const panel of reportPanels) {
  bindReportCases(panel, plannedDateHint, () => {
    updatePanelPlannedDates(panel);
    validateForm();
  });
  bindDaysToExclude(panel, dayToExcludeTemplate, dayRangeToExcludeTemplate, validateForm);
}

reportForm.addEventListener('reset', event => {
  event.preventDefault();
  reportPanels.forEach(panel => resetReportRows(panel, plannedDateHint));
  reportForm.querySelectorAll('input').forEach(input => {
    if (input.type !== 'checkbox' && !input.readOnly) input.value = '';
    input.setCustomValidity('');
  });
  calculationDate.value = today();
  showResult(result);
  calculationResult.hidden = true;
  tabs[0].click();
  updateLongCaseWarnings();
});

function updateLongCaseWarnings() {
  reportForm.querySelectorAll('[data-form-field="actualSubmissionDate"]').forEach(input => {
    const planned = parseDate(input.closest('tr').querySelector('[data-form-field="plannedSubmissionDate"]').textContent);
    const actual = parseDate(input.value);
    const days = planned && actual && input.validity.valid
      ? calendarDaysBetween(planned, actual)
      : 0;
    const cell = input.closest('td');
    const note = cell.querySelector('.long-case-note');
    const message = days > 30 ? `Долгая работа над кейсом: ${days} дн. (более 30).` : '';
    cell.classList.toggle('long-case-warning', days > 30);
    note.textContent = message;
    note.hidden = !message;
  });
}

function updatePanelPlannedDates(panel) {
  updateReportRevisionPlannedDates(panel, plannedDateHint, updateLongCaseWarnings);
}

reportForm.addEventListener('submit', async function calculatePenalty(event) {
  event.preventDefault();
  const data = validatedRequest();
  if (!data) return;
  submit.disabled = true;
  calculationResult.hidden = true;
  const loadingTime = showCalculationCat();
  try {
    const response = await postRequest('/api/mer-decision/reports/penalty-calculation', data);
    const calculation = await response.json();
    renderCalculation(calculationResult, modeRoot.querySelector('#mer-decision-result-case-template'), calculation);
    showResult(result, `Неустойка: ${calculation.totalPenalty}.`);
  } catch (error) {
    showResult(result, error.message, true);
  } finally {
    await loadingTime;
    hideCalculationCat();
    submit.disabled = false;
  }
});

function validatedRequest() {
  showResult(result);
  validateForm();
  const invalid = reportForm.querySelector('input:invalid');
  if (invalid) {
    const report = invalid.closest('[data-report]');
    if (report) tabs[reportPanels.indexOf(report)].click();
    invalid.reportValidity();
    return null;
  }
  return getRequestData(reportForm);
}

modeRoot.querySelector('#mer-decision-export-report').addEventListener('click', async function exportPenalty(event) {
  const data = validatedRequest();
  if (!data) return;
  const button = event.currentTarget;
  button.disabled = true;
  showResult(result, 'Готовим Excel…');
  try {
    const response = await postRequest('/api/mer-decision/reports/penalty-calculation/export', data);
    await downloadXlsx(modeRoot.querySelector('#mer-decision-calculation-download'), response);
    showResult(result, 'Файл XLSX подготовлен.');
  } catch (error) {
    showResult(result, error.message, true);
  } finally {
    button.disabled = false;
  }
});

function stageNumberError(value) {
  return /^\d+$/.test(value) && Number(value) >= 1 && Number(value) <= 10
    ? '' : 'Укажите номер этапа целым числом от 1 до 10.';
}

function contractNumberError(value) {
  return /^(?:2[5-9]|[3-9]\d)-\d{6}$/.test(value)
    ? '' : 'Введите номер в формате 70-20XX-XXXXXX с годом от 2025 до 2099.';
}

function stageAmountError(value) {
  return isCompleteAmount(value)
    ? '' : 'Укажите сумму дебиторской задолженности с точностью до двух знаков после запятой.';
}

function validateForm() {
  stageNumber.setCustomValidity(stageNumberError(stageNumber.value));
  contractNumber.setCustomValidity(contractNumberError(contractNumber.value));
  stageAmount.setCustomValidity(stageAmountError(stageAmount.value));

  const parsedCalculationDate = parseDate(calculationDate.value);
  reportPlannedSubmissionDate.setCustomValidity(dateError(reportPlannedSubmissionDate.value, parsedCalculationDate));
  reportActualSubmissionDate.setCustomValidity(dateError(reportActualSubmissionDate.value, parsedCalculationDate));

  for (const report of reportPanels) {
    const previousActualSubmissionDate = validateReportCases(report, reportActualSubmissionDate, parsedCalculationDate);
    const reportApprovalDate = report.querySelector('[name="reportApprovalDate"]');
    reportApprovalDate.setCustomValidity(dateError(reportApprovalDate.value, parsedCalculationDate));
    validateDateOrder(reportApprovalDate, previousActualSubmissionDate, 'Согласование не может предшествовать последней подаче отчёта.');

    validateDaysToExclude(report, reportPlannedSubmissionDate, parsedCalculationDate);
  }

  plannedCompletionDate.setCustomValidity(dateError(plannedCompletionDate.value, parsedCalculationDate));
  actualCompletionDate.setCustomValidity(dateError(actualCompletionDate.value, parsedCalculationDate));

  calculationDate.setCustomValidity(dateError(calculationDate.value));

  updateLongCaseWarnings();
}

function fillRequestData(data) {
  checkRequestData(data);
  reportForm.reset();
  stageNumber.value = data.stageNumber ?? '';
  contractNumber.value = data.contractNumber?.slice(CONTRACT_NUMBER_PREFIX.length) ?? '';
  stageAmount.value = data.stageAmount ?? '';
  formatAmount(stageAmount);
  reportPlannedSubmissionDate.value = data.reportPlannedSubmissionDate ?? '';
  reportActualSubmissionDate.value = data.reportActualSubmissionDate ?? '';
  for (const panel of reportPanels) {
    const report = data[panel.dataset.report];
    fillReportCases(panel, report.cases);
    panel.querySelector('[name="reportApprovalDate"]').value = report.reportApprovalDate ?? '';
    fillDaysToExclude(panel, report.daysToExclude, dayToExcludeTemplate, dayRangeToExcludeTemplate);
    updatePanelPlannedDates(panel);
  }
  plannedCompletionDate.value = data.technicalReport.plannedCompletionDate ?? '';
  actualCompletionDate.value = data.technicalReport.actualCompletionDate ?? '';
  calculationDate.value = data.calculationDate ?? '';
  validateForm();
}

const importRequestData = modeRoot.querySelector('#mer-decision-import-request-data');
const exportRequestData = modeRoot.querySelector('#mer-decision-export-request-data');
const requestDataFile = modeRoot.querySelector('#mer-decision-request-data-file');
const requestDataDownload = modeRoot.querySelector('#mer-decision-request-data-download');
const resetRequestForm = modeRoot.querySelector('#mer-decision-reset-form');
const exportCalculation = modeRoot.querySelector('#mer-decision-export-report');

importRequestData.addEventListener('click', () => requestDataFile.click());

requestDataFile.addEventListener('change', async function importData() {
  const file = requestDataFile.files[0];
  if (!file) return;
  if (!requestFileAvailable()) {
    requestDataFile.value = '';
    return;
  }
  setRequestFileBusy(true);
  showResult(result, 'Загружаем исходные данные…');
  try {
    const saved = await readJsonFile(file);
    const { calculationMode, ...data } = saved;
    if (calculationMode !== 'mer-decision') {
      throw Error('Для этого режима выберите файл из раздела «Решение Минэкономразвития».');
    }
    fillRequestData(data);
    showResult(result, 'Исходные данные загружены из файла.');
  } catch (error) {
    showResult(result, error instanceof SyntaxError ? `Ошибка JSON: ${error.message}` : error.message, true);
  } finally {
    requestDataFile.value = '';
    setRequestFileBusy(false);
  }
});

exportRequestData.addEventListener('click', function exportData() {
  if (!requestFileAvailable()) return;
  setRequestFileBusy(true);
  showResult(result, 'Готовим файл с исходными данными…');
  try {
    const data = getRequestData(reportForm);
    checkRequestData(data);
    const json = JSON.stringify({ ...data, calculationMode: 'mer-decision' }, null, 2) + '\n';
    const fileName = `${data.contractNumber}_№${data.stageNumber ?? ''}_${data.calculationDate}_mer-decision.json`;
    downloadFile(requestDataDownload, new Blob([json], { type: 'application/json;charset=utf-8' }), fileName);
    showResult(result, 'Файл с исходными данными подготовлен.');
  } catch (error) {
    showResult(result, error.message, true);
  } finally {
    setRequestFileBusy(false);
  }
});

function requestFileAvailable() {
  if (importRequestData.disabled || exportRequestData.disabled || submit.disabled || exportCalculation.disabled) {
    showResult(result, 'Дождитесь завершения текущей операции.');
    return false;
  }
  return true;
}

function setRequestFileBusy(busy) {
  importRequestData.disabled = busy;
  exportRequestData.disabled = busy;
  requestDataFile.disabled = busy;
  submit.disabled = busy;
  resetRequestForm.disabled = busy;
  exportCalculation.disabled = busy;
}
