export const CATEGORIES = [
  { id: 'CONCERT', label: 'Concert', bar: 'bg-ember' },
  { id: 'THEATRE', label: 'Theatre', bar: 'bg-wine' },
  { id: 'SPORTS', label: 'Sports', bar: 'bg-pine' },
  { id: 'CONFERENCE', label: 'Conference', bar: 'bg-slate' },
];

export function categoryOf(id) {
  return CATEGORIES.find((item) => item.id === id) ?? { id, label: id, bar: 'bg-gold' };
}
