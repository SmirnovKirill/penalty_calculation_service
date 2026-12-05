export function fillCalculationDays(panel, overdueDays, daysToExclude, daysForCalculation) {
  panel.querySelectorAll('[data-result-exclusion-details]').forEach(details => details.hidden = daysToExclude.length === 0);
  panel.querySelector('[data-result-field="overdueDays.length"]').textContent = overdueDays.length;
  panel.querySelector('[data-result-field="overdueDays"]').textContent = overdueDays.join(', ') || 'нет';
  panel.querySelector('[data-result-field="daysToExclude.length"]').textContent = daysToExclude.length;
  panel.querySelector('[data-result-field="daysToExclude"]').textContent = daysToExclude.join(', ') || 'нет';
  panel.querySelector('[data-result-field="daysForCalculation.length"]').textContent = daysForCalculation.length;
  panel.querySelector('[data-result-field="daysForCalculation"]').textContent = daysForCalculation.join(', ') || 'нет';
}
