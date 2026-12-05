import { dateError, validateDateOrder } from './form-validation.js';

export function bindReportCases(panel, plannedDateHint, onCasesChanged) {
  const rows = panel.querySelector('[data-form-field="cases"]');

  rows.addEventListener('change', ({ target }) => {
    if (target.matches('[data-form-field="remarksCorrected"]')) updateCases();
  });

  panel.querySelector('.add-case').addEventListener('click', () => {
    const row = addCaseRow(panel);
    updateCases();
    row.querySelector('[data-date]').focus();
  });

  rows.addEventListener('click', ({ target }) => {
    if (!target.matches('.remove-case')) return;
    const row = target.closest('tr');
    if (rows.rows.length === 1) clearCaseRow(row, plannedDateHint);
    else {
      const shared = row.querySelector('.shared');
      if (shared) rows.rows[1].append(shared);
      row.remove();
    }
    updateCases();
  });

  function updateCases() {
    updateCaseNumbers(rows);
    onCasesChanged();
  }
}

function updateCaseNumbers(rows) {
  let number = 1;
  for (const row of rows.rows) {
    row.querySelector('[data-form-field="caseNumber"]').value = number;
    if (row.querySelector('[data-form-field="remarksCorrected"]').checked) number++;
  }
}

function addCaseRow(panel) {
  const rows = panel.querySelector('[data-form-field="cases"]');
  rows.append(panel.querySelector('[data-form-case-template]').content.cloneNode(true));
  return rows.lastElementChild;
}

function clearCaseRow(row, plannedDateHint) {
  row.querySelectorAll('.case-cell input').forEach(input => {
    if (input.type === 'checkbox') input.checked = true;
    else input.value = '';
    input.setCustomValidity('');
  });
  const planned = row.querySelector('[data-form-field="plannedSubmissionDate"]');
  planned.classList.remove('error');
  planned.textContent = plannedDateHint;
}

export function bindDaysToExclude(panel, dayTemplate, rangeTemplate, onChange) {
  panel.querySelector('.add-day-to-exclude').addEventListener('click', () => {
    addDayToExclude(panel, dayTemplate).querySelector('[name="days"]').focus();
    onChange();
  });

  panel.querySelector('.add-day-range-to-exclude').addEventListener('click', () => {
    addDayRangeToExclude(panel, rangeTemplate).querySelector('[name="startDate"]').focus();
    onChange();
  });

  panel.querySelector('.days-to-exclude-list').addEventListener('click', ({ target }) => {
    if (!target.matches('.remove-day-to-exclude')) return;
    target.closest('.day-to-exclude-row').remove();
    onChange();
  });

  panel.querySelector('.day-ranges-to-exclude-list').addEventListener('click', ({ target }) => {
    if (!target.matches('.remove-day-range-to-exclude')) return;
    target.closest('.day-range-to-exclude-row').remove();
    onChange();
  });
}

function addDayToExclude(panel, template, dayToExclude = '') {
  const rows = panel.querySelector('.days-to-exclude-list');
  rows.append(template.content.cloneNode(true));
  const row = rows.lastElementChild;
  row.querySelector('[name="days"]').value = dayToExclude;
  return row;
}

function addDayRangeToExclude(panel, template, startDate = '', endDate = '') {
  const rows = panel.querySelector('.day-ranges-to-exclude-list');
  rows.append(template.content.cloneNode(true));
  const row = rows.lastElementChild;
  row.querySelector('[name="startDate"]').value = startDate;
  row.querySelector('[name="endDate"]').value = endDate;
  return row;
}

export function resetReportRows(panel, plannedDateHint) {
  const rows = panel.querySelector('[data-form-field="cases"]');
  [...rows.rows].slice(1).forEach(row => row.remove());
  clearCaseRow(rows.rows[0], plannedDateHint);
  updateCaseNumbers(rows);
  panel.querySelector('.days-to-exclude-list').replaceChildren();
  panel.querySelector('.day-ranges-to-exclude-list').replaceChildren();
}

export function validateReportCases(report, submitted, calculationDate) {
  let previousActualSubmissionDate = submitted;
  const caseRows = report.querySelector('[data-form-field="cases"]');
  for (const caseRow of caseRows.rows) {
    const returnedForRevisionDate = caseRow.querySelector('[data-form-field="returnedForRevisionDate"]');
    returnedForRevisionDate.setCustomValidity(dateError(returnedForRevisionDate.value, calculationDate));
    validateDateOrder(returnedForRevisionDate, previousActualSubmissionDate, 'Возврат на доработку не может предшествовать предыдущей подаче отчёта.');

    const actualSubmissionDate = caseRow.querySelector('[data-form-field="actualSubmissionDate"]');
    actualSubmissionDate.setCustomValidity(dateError(actualSubmissionDate.value, calculationDate));
    validateDateOrder(actualSubmissionDate, returnedForRevisionDate, 'Подача доработанного отчёта не может предшествовать возврату на доработку.');
    previousActualSubmissionDate = actualSubmissionDate;

    const remarksCorrected = caseRow.querySelector('[data-form-field="remarksCorrected"]');
    remarksCorrected.setCustomValidity(caseRow === caseRows.lastElementChild && !remarksCorrected.checked
      ? 'Замечания не устранены. Отчет не может быть принят.' : '');
  }
  return previousActualSubmissionDate;
}

export function validateDaysToExclude(report, reportPlannedSubmissionDate, calculationDate) {
  report.querySelectorAll('.days-to-exclude-list [name="days"]').forEach(dayToExclude => {
    dayToExclude.setCustomValidity(dateError(dayToExclude.value, calculationDate));
    validateDateOrder(dayToExclude, reportPlannedSubmissionDate, 'Исключаемая дата не может предшествовать плановой дате подачи отчётности.');
  });
  for (const range of report.querySelector('.day-ranges-to-exclude-list').children) {
    const startDate = range.querySelector('[name="startDate"]');
    const endDate = range.querySelector('[name="endDate"]');
    startDate.setCustomValidity(dateError(startDate.value, calculationDate));
    endDate.setCustomValidity(dateError(endDate.value, calculationDate));
    validateDateOrder(startDate, reportPlannedSubmissionDate, 'Начало интервала не может предшествовать плановой дате подачи отчётности.');
    validateDateOrder(endDate, reportPlannedSubmissionDate, 'Конец интервала не может предшествовать плановой дате подачи отчётности.');
    validateDateOrder(endDate, startDate, 'Конец интервала не может предшествовать его началу.');
  }
}

export function fillReportCases(panel, cases) {
  const rows = panel.querySelector('[data-form-field="cases"]');
  while (rows.rows.length < cases.length) addCaseRow(panel);
  cases.forEach((item, index) => {
    const row = rows.rows[index];
    row.querySelector('[data-form-field="returnedForRevisionDate"]').value = item.returnedForRevisionDate ?? '';
    row.querySelector('[data-form-field="actualSubmissionDate"]').value = item.actualSubmissionDate ?? '';
    row.querySelector('[data-form-field="remarksCorrected"]').checked = item.remarksCorrected ?? true;
  });
  updateCaseNumbers(rows);
}

export function fillDaysToExclude(panel, daysToExclude, dayTemplate, rangeTemplate) {
  for (const day of daysToExclude.days) addDayToExclude(panel, dayTemplate, day);
  for (const range of daysToExclude.dayRanges) addDayRangeToExclude(panel, rangeTemplate, range.startDate, range.endDate);
}
