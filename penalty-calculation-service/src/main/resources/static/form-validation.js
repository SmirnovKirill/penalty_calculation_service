export const MIN_SUPPORTED_YEAR = 2022;
export const MAX_SUPPORTED_YEAR = 2050;

export function parseDate(value) {
  if (!/^\d{2}\.\d{2}\.\d{4}$/.test(value)) return null;
  const [day, month, year] = value.split('.').map(Number);
  const date = new Date(year, month - 1, day);
  return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day ? date : null;
}

export function dateError(value, calculationDate = null, allowFuture = false) {
  if (!value) return 'Укажите дату.';
  const date = parseDate(value);
  if (!date) return 'Введите корректную дату в формате дд.мм.гггг.';
  if (date.getFullYear() < MIN_SUPPORTED_YEAR) return `Дата не может быть раньше 01.01.${MIN_SUPPORTED_YEAR}.`;
  if (date.getFullYear() > MAX_SUPPORTED_YEAR) return `Дата не может быть позже 31.12.${MAX_SUPPORTED_YEAR}.`;
  if (!allowFuture && date > new Date()) return 'Дата не может быть в будущем.';
  if (calculationDate && date > calculationDate) return 'Дата не может быть позже даты расчёта.';
  return '';
}

export function formatDate(input) {
  const beforeCaret = input.value.slice(0, input.selectionStart).replace(/\D/g, '').length;
  input.value = input.value.replace(/\D/g, '').slice(0, 8)
    .replace(/^(\d{2})(\d)/, '$1.$2').replace(/^(\d{2}\.\d{2})(\d)/, '$1.$2');
  const caret = beforeCaret + (beforeCaret > 2) + (beforeCaret > 4);
  input.setSelectionRange(caret, caret);
}

export function normalizeAmount(value) {
  return value.replace(/\s/g, '').replace(',', '.');
}

export function isCompleteAmount(value) {
  return /^\d+(\.\d{1,2})?$/.test(normalizeAmount(value));
}

export function isAmountDraft(value) {
  return /^\d*([.,]\d{0,2})?$/.test(value);
}

export function formatAmount(input, maxDigits = Infinity, groupThousands = true) {
  const value = input.value.replace(/[^\d.,]/g, '');
  let [integer, decimals = ''] = value.split(/[.,]/);
  integer = integer.slice(0, maxDigits);
  const separator = integer.length < maxDigits ? value.match(/[.,]/)?.[0] ?? '' : '';
  let remainingCharacters = input.value.slice(0, input.selectionStart).replace(/[^\d.,]/g, '').length;

  input.value = (groupThousands ? integer.replace(/\B(?=(\d{3})+(?!\d))/g, ' ') : integer)
    + separator + decimals.slice(0, Math.min(2, maxDigits - integer.length));

  // Восстанавливаем курсор, не учитывая добавленные пробелы.
  let caretPosition = 0;
  while (remainingCharacters > 0 && caretPosition < input.value.length) {
    if (input.value[caretPosition] !== ' ') remainingCharacters--;
    caretPosition++;
  }
  input.setSelectionRange(caretPosition, caretPosition);
}

export function validateDateOrder(input, previous, message) {
  if (input.validity.valid && previous.validity.valid && parseDate(input.value) < parseDate(previous.value)) {
    input.setCustomValidity(message);
  }
}

export function calendarDaysBetween(start, end) {
  const calendarDay = date => Date.UTC(date.getFullYear(), date.getMonth(), date.getDate());
  return (calendarDay(end) - calendarDay(start)) / 86400000;
}

export function today() {
  const date = new Date();
  return `${String(date.getDate()).padStart(2, '0')}.${String(date.getMonth() + 1).padStart(2, '0')}.${date.getFullYear()}`;
}
