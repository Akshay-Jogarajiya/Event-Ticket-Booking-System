import { categoryOf } from '../catalog';
import { bookState, formatWhen, money } from '../format';

export default function EventCard({ event, index, onBook }) {
  const category = categoryOf(event.category);
  const state = bookState(event);

  return (
    <article className="relative rounded-[1.7rem] bg-paper text-ink shadow-[0_24px_50px_rgba(0,0,0,0.28)]">
      <span className="absolute top-1/2 -left-3 hidden h-6 w-6 -translate-y-1/2 rounded-full bg-ink md:block" aria-hidden="true" />
      <span className="absolute top-1/2 -right-3 hidden h-6 w-6 -translate-y-1/2 rounded-full bg-ink md:block" aria-hidden="true" />
      <div className="grid md:grid-cols-[8.5rem_1fr]">
        <div className={`flex items-center justify-between gap-4 rounded-t-[1.7rem] px-5 py-4 text-paper md:flex-col md:items-start md:justify-between md:rounded-l-[1.7rem] md:rounded-tr-none md:py-6 ${category.bar}`}>
          <span className="font-display text-3xl italic leading-none">{String(index + 1).padStart(2, '0')}</span>
          <span className="text-[11px] font-medium uppercase tracking-[0.28em] md:[writing-mode:vertical-rl] md:rotate-180">{category.label}</span>
        </div>
        <div className="relative px-5 py-5 sm:px-7">
          <div className="absolute top-5 bottom-5 left-0 hidden border-l border-dashed border-ink/15 md:block" />
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <p className="font-mono text-[11px] tracking-[0.28em] text-ink/45">{event.eventCode}</p>
              <h2 className="mt-1 font-display text-3xl leading-none tracking-tight sm:text-4xl">{event.name}</h2>
              <p className="mt-3 text-sm text-ink/70">{event.venue}</p>
              <p className="mt-1 text-sm text-ink/70">{formatWhen(event.eventDateTime)}</p>
            </div>
            <div className="text-left sm:text-right">
              <p className="font-display text-3xl">{money(event.ticketPrice)}</p>
              <p className="text-[11px] uppercase tracking-[0.18em] text-ink/45">per seat</p>
            </div>
          </div>
          <div className="mt-6 flex flex-wrap items-center justify-between gap-3">
            <p className="text-sm text-ink/70">
              {event.seatsAvailable > 0 ? `${event.seatsAvailable} seats open` : 'No seats open'}
              {state.reason ? <span className="ml-2 text-ember">{state.reason}</span> : null}
            </p>
            <button
              type="button"
              disabled={!state.bookable}
              onClick={() => onBook(event)}
              className="rounded-full bg-ink px-6 py-2.5 text-sm font-medium text-paper transition hover:bg-ember disabled:cursor-not-allowed disabled:bg-ink/20 disabled:text-ink/40"
            >
              Book
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
