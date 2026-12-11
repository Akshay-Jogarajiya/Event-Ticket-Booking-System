const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

function parts(value) {
  if (!value) return null;
  const normalized = value.length === 16 ? `${value}:00` : value;
  const [date, time] = normalized.split('T');
  if (!date || !time) return null;
  const [year, month, day] = date.split('-').map(Number);
  const [hour, minute, second] = time.split(':').map(Number);
  if ([year, month, day, hour, minute].some(Number.isNaN)) return null;
  return { year, month, day, hour, minute, second: second || 0 };
}

export function formatWhen(value) {
  const clock = parts(value);
  if (!clock) return 'Time unset';
  const weekday = DAYS[new Date(Date.UTC(clock.year, clock.month - 1, clock.day)).getUTCDay()];
  const hh = String(clock.hour).padStart(2, '0');
  const mm = String(clock.minute).padStart(2, '0');
  return `${weekday} ${clock.day} ${MONTHS[clock.month - 1]} ${clock.year} · ${hh}:${mm} UTC`;
}

export function hasStarted(value) {
  const clock = parts(value);
  if (!clock) return false;
  const instant = Date.UTC(clock.year, clock.month - 1, clock.day, clock.hour, clock.minute, clock.second);
  return instant <= Date.now();
}

export function money(value) {
  const amount = Number(value);
  if (Number.isNaN(amount)) return '—';
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(amount);
}

export function lineTotal(price, tickets) {
  const cents = Math.round(Number(price) * 100) * Number(tickets);
  if (Number.isNaN(cents)) return 0;
  return cents / 100;
}

export function bookState(event) {
  if (hasStarted(event.eventDateTime)) {
    return { bookable: false, reason: 'Already started' };
  }
  if (!event.seatsAvailable) {
    return { bookable: false, reason: 'Sold out' };
  }
  return { bookable: true, reason: '' };
}
