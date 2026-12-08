import { checkDateFields, checkObjectFields } from '../calculation-ui.js';
import { isAmountDraft, MAX_SUPPORTED_YEAR, normalizeAmount } from '../form-validation.js';
import { checkDaysToExclude, checkReportCases, readDaysToExclude, readReportCases } from '../report-request.js';

export const CONTRACT_NUMBER_PREFIX = '70-20';
const MIN_CONTRACT_YEAR = 2025;
const CONTRACT_NUMBER_ERROR = `Введите номер в формате 70-20XX-XXXXXX с годом от ${MIN_CONTRACT_YEAR} до ${MAX_SUPPORTED_YEAR}.`;

export function getRequestData(reportForm) {
  const value = name => reportForm.elements.namedItem(name).value;
  const stageNumber = value('stageNumber');
  const grantReport = reportForm.querySelector('#mer-decision-grant-report');
  const extraBudgetReport = reportForm.querySelector('#mer-decision-extra-budget-report');
  const technicalReport = reportForm.querySelector('#mer-decision-technical-report');

  return {
    formatVersion: 1,
    stageNumber: stageNumber ? Number(stageNumber) : null,
    contractNumber: `${CONTRACT_NUMBER_PREFIX}${value('contractNumber')}`,
    stageAmount: normalizeAmount(value('stageAmount')),
    reportPlannedSubmissionDate: value('reportPlannedSubmissionDate'),
    reportActualSubmissionDate: value('reportActualSubmissionDate'),
    grantReport: getReportRequestData(grantReport),
    extraBudgetReport: getReportRequestData(extraBudgetReport),
    technicalReport: {
      ...getReportRequestData(technicalReport),
      plannedCompletionDate: value('plannedCompletionDate'),
      actualCompletionDate: value('actualCompletionDate'),
    },
    calculationDate: value('calculationDate'),
  };
}

function getReportRequestData(panel) {
  return {
    cases: readReportCases(panel),
    reportApprovalDate: panel.querySelector('[name="reportApprovalDate"]').value,
    daysToExclude: readDaysToExclude(panel),
  };
}

export function checkRequestData(data) {
  const reports = ['grantReport', 'extraBudgetReport', 'technicalReport'];
  checkObjectFields(data, 'Запрос', ['formatVersion', 'stageNumber', 'contractNumber', 'stageAmount', 'reportPlannedSubmissionDate', 'reportActualSubmissionDate', ...reports, 'calculationDate']);
  if (data.formatVersion !== 1) throw Error('formatVersion: поддерживается только версия 1.');
  if ('stageNumber' in data && data.stageNumber !== null && (!Number.isInteger(data.stageNumber) || data.stageNumber < 1 || data.stageNumber > 10)) throw Error('stageNumber: укажите номер этапа целым числом от 1 до 10.');
  if ('contractNumber' in data) checkContractNumberDraft(data.contractNumber);
  if ('stageAmount' in data && typeof data.stageAmount !== 'string') throw Error('stageAmount: передайте сумму дебиторской задолженности строкой для сохранения точности.');
  if ('stageAmount' in data && !isAmountDraft(data.stageAmount)) throw Error('stageAmount: укажите сумму дебиторской задолженности цифрами, с точностью до двух знаков после запятой.');
  checkDateFields(data, 'Запрос', ['reportPlannedSubmissionDate', 'reportActualSubmissionDate']);
  for (const reportName of reports) {
    const report = data[reportName];
    const dateFields = ['reportApprovalDate', ...(reportName === 'technicalReport' ? ['plannedCompletionDate', 'actualCompletionDate'] : [])];
    checkObjectFields(report, reportName, ['cases', 'daysToExclude', ...dateFields]);
    checkReportCases(report.cases, `${reportName}.cases`);
    checkDateFields(report, reportName, dateFields);
    checkDaysToExclude(report.daysToExclude, `${reportName}.daysToExclude`);
  }
  checkDateFields(data, 'Запрос', ['calculationDate']);
}

function checkContractNumberDraft(value) {
  if (typeof value !== 'string' || !value.startsWith(CONTRACT_NUMBER_PREFIX)
      || !/^(?:\d{0,2}|\d{2}-\d{1,6})$/.test(value.slice(CONTRACT_NUMBER_PREFIX.length))) {
    throw Error('contractNumber: ожидается номер в формате 70-20XX-XXXXXX.');
  }
  const suffix = value.slice(CONTRACT_NUMBER_PREFIX.length);
  if (suffix.length >= 2 && !isContractYearSupported(suffix)) {
    throw Error(`contractNumber: ${CONTRACT_NUMBER_ERROR}`);
  }
}

export function contractNumberError(value) {
  return /^\d{2}-\d{6}$/.test(value) && isContractYearSupported(value) ? '' : CONTRACT_NUMBER_ERROR;
}

function isContractYearSupported(value) {
  const year = Number(`20${value.slice(0, 2)}`);
  return year >= MIN_CONTRACT_YEAR && year <= MAX_SUPPORTED_YEAR;
}
