import { checkDateFields, checkObjectFields } from './calculation-ui.js';

export function readReportCases(panel) {
  return [...panel.querySelector('[data-form-field="cases"]').rows].map(row => ({
    returnedForRevisionDate: row.querySelector('[data-form-field="returnedForRevisionDate"]').value,
    actualSubmissionDate: row.querySelector('[data-form-field="actualSubmissionDate"]').value,
    remarksCorrected: row.querySelector('[data-form-field="remarksCorrected"]').checked,
  }));
}

export function readDaysToExclude(panel) {
  return {
    days: [...panel.querySelectorAll('.days-to-exclude-list [name="days"]')].map(input => input.value),
    dayRanges: [...panel.querySelector('.day-ranges-to-exclude-list').children].map(row => ({
      startDate: row.querySelector('[name="startDate"]').value,
      endDate: row.querySelector('[name="endDate"]').value,
    })),
  };
}

export function checkReportCases(cases, path) {
  if (!Array.isArray(cases)) throw Error(`${path}: ожидается массив кейсов.`);
  cases.forEach((item, index) => {
    const casePath = `${path}[${index}]`;
    checkObjectFields(item, casePath, ['returnedForRevisionDate', 'actualSubmissionDate', 'remarksCorrected']);
    checkDateFields(item, casePath, ['returnedForRevisionDate', 'actualSubmissionDate']);
    if ('remarksCorrected' in item && typeof item.remarksCorrected !== 'boolean') {
      throw Error(`${casePath}.remarksCorrected: ожидается true или false.`);
    }
  });
}

export function checkDaysToExclude(daysToExclude, path) {
  checkObjectFields(daysToExclude, path, ['days', 'dayRanges']);
  if (!Array.isArray(daysToExclude.days) || daysToExclude.days.some(day => typeof day !== 'string')) {
    throw Error(`${path}.days: ожидается массив строк с датами.`);
  }
  if (!Array.isArray(daysToExclude.dayRanges)) throw Error(`${path}.dayRanges: ожидается массив интервалов дат.`);
  daysToExclude.dayRanges.forEach((range, index) => {
    const rangePath = `${path}.dayRanges[${index}]`;
    checkObjectFields(range, rangePath, ['startDate', 'endDate']);
    if (typeof range.startDate !== 'string' || typeof range.endDate !== 'string') {
      throw Error(`${rangePath}: укажите startDate и endDate строками дд.мм.гггг.`);
    }
  });
}
