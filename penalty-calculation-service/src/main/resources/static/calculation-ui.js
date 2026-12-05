import { dateError } from './form-validation.js';

export function loadFormTemplates(root) {
  for (const placeholder of root.querySelectorAll('[data-form-template]')) {
    const template = root.querySelector(`#${placeholder.dataset.formTemplate}`);
    placeholder.replaceWith(template.content.cloneNode(true));
  }
}

export function showResult(output, message = '', error = false) {
  output.textContent = message;
  output.classList.toggle('error', error);
  output.setAttribute('role', error ? 'alert' : 'status');
}

export function bindReportTabs(tabs, panels) {
  tabs.forEach((tab, index) => tab.addEventListener('click', () => {
    tabs.forEach((button, i) => {
      button.classList.toggle('active', i === index);
      panels[i].hidden = i !== index;
    });
  }));
}

export function updateReportRevisionPlannedDates(panel, plannedDateHint, onDateChanged) {
  panel.querySelectorAll('[data-form-field="returnedForRevisionDate"]').forEach(input => {
    updatePlannedDate(input, plannedDateHint, onDateChanged);
  });
}

async function updatePlannedDate(input, plannedDateHint, onDateChanged) {
  const row = input.closest('tr');
  const cell = row.querySelector('[data-form-field="plannedSubmissionDate"]');
  const caseNumber = Number(row.querySelector('[data-form-field="caseNumber"]').value);
  const firstRowForCase = [...row.parentElement.rows]
    .find(candidate => Number(candidate.querySelector('[data-form-field="caseNumber"]').value) === caseNumber);
  const value = firstRowForCase?.querySelector('[data-form-field="returnedForRevisionDate"]').value;
  cell.classList.remove('error');
  cell.textContent = plannedDateHint;
  onDateChanged();
  if (!Number.isInteger(caseNumber) || caseNumber < 1 || !value || dateError(value)) return;
  cell.textContent = '…';
  try {
    const params = new URLSearchParams({ caseNumber, returnedForRevisionDate: value });
    const response = await fetch(`/api/reports/revision-planned-date?${params}`);
    const data = await response.json();
    if (!response.ok) throw new Error(data.detail || 'Не удалось рассчитать дату. Проверьте наличие календаря для выбранного года.');
    cell.textContent = data.plannedSubmissionDate;
    onDateChanged();
  } catch (error) {
    cell.textContent = error.message;
    cell.classList.add('error');
  }
}

export async function postRequest(path, data) {
  const response = await fetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  });
  if (!response.ok) {
    const error = await response.json();
    throw Error(error.detail || 'Не удалось выполнить запрос. Проверьте данные и повторите попытку.');
  }
  return response;
}

export function downloadFile(link, blob, fileName) {
  const url = URL.createObjectURL(blob);
  link.href = url;
  link.download = fileName;
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 0);
}

export async function downloadXlsx(link, response) {
  const disposition = response.headers.get('Content-Disposition') || '';
  const encodedName = disposition.match(/filename\*=UTF-8''([^;]+)/i)?.[1];
  const fileName = encodedName ? decodeURIComponent(encodedName)
    : disposition.match(/filename="?([^";]+)"?/i)?.[1] || 'penalty_calculation.xlsx';
  downloadFile(link, await response.blob(), fileName);
}

export async function readJsonFile(file) {
  const data = JSON.parse((await file.text()).replace(/^\uFEFF/, ''));
  if (!data || typeof data !== 'object' || Array.isArray(data)) throw Error('Запрос: ожидается объект.');
  return data;
}

export function checkObjectFields(value, path, allowedFields) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw Error(`${path}: ожидается объект.`);
  const extra = Object.keys(value).filter(key => !allowedFields.includes(key));
  if (extra.length) throw Error(`${path}: неизвестные поля ${extra.join(', ')}. Они не могут быть перенесены в форму.`);
}

export function checkDateFields(value, path, fields) {
  for (const field of fields) {
    if (field in value && value[field] !== null && typeof value[field] !== 'string') {
      throw Error(`${path}.${field}: укажите дату строкой дд.мм.гггг.`);
    }
  }
}
