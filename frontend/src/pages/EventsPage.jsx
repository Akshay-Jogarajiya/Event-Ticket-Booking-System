import { useEffect, useState } from 'react';
import { errorText, searchPath } from '../api';
import { useAuth, useAuthedApi } from '../auth';
import { CATEGORIES } from '../catalog';
import BookSheet from '../components/BookSheet';
import EventCard from '../components/EventCard';
import { Banner, Button, EmptyState, Field, TicketsSkeleton, fieldClass } from '../components/ui';

const blank = {
  name: '',
  venue: '',
  category: '',
  from: '',
  to: '',
  minPrice: '',
  maxPrice: '',
};

function hasFilters(filters) {
  return Object.values(filters).some((value) => String(value).trim() !== '');
}

export default function EventsPage() {
  const { token } = useAuth();
  const call = useAuthedApi();
  const [draft, setDraft] = useState(blank);
  const [applied, setApplied] = useState(null);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);
  const [booking, setBooking] = useState(null);

  useEffect(() => {
    document.title = 'The house list · Marquee';
  }, []);

  useEffect(() => {
    if (!token) return undefined;
    let ignore = false;
    setLoading(true);
    setError('');
    const path = applied ? searchPath(applied) : '/api/events';
    call(path)
      .then((data) => {
        if (!ignore) setEvents(data);
      })
      .catch((cause) => {
        if (!ignore) setError(errorText(cause));
      })
      .finally(() => {
        if (!ignore) setLoading(false);
      });
    return () => {
      ignore = true;
    };
  }, [token, applied, reloadKey, call]);

  function update(key, value) {
    setDraft((current) => ({ ...current, [key]: value }));
  }

  function apply(event) {
    event.preventDefault();
    setApplied(hasFilters(draft) ? { ...draft } : null);
  }

  const searching = Boolean(applied);

  return (
    <div>
      <header className="mb-8 grid items-end gap-8 lg:grid-cols-[1.4fr_0.7fr]">
        <div>
          <p className="text-[11px] uppercase tracking-[0.38em] text-gold">The house list</p>
          <h1 className="mt-3 font-display text-5xl leading-[0.92] tracking-tight sm:text-7xl">
            Nights worth leaving for.
          </h1>
        </div>
        <p className="max-w-sm text-mist">
          The list below is still ahead of the clock. Search when you want the whole archive, including nights that have already begun.
        </p>
      </header>

      <form onSubmit={apply} className="mb-8 rounded-[1.6rem] border-t-2 border-gold bg-paper p-4 text-ink sm:p-6">
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          <Field label="Name">
            <input className={fieldClass} value={draft.name} onChange={(change) => update('name', change.target.value)} placeholder="Night, artist, title" />
          </Field>
          <Field label="Venue">
            <input className={fieldClass} value={draft.venue} onChange={(change) => update('venue', change.target.value)} placeholder="Hall, ground, room" />
          </Field>
          <Field label="From" hint="UTC">
            <input className={fieldClass} type="datetime-local" value={draft.from} onChange={(change) => update('from', change.target.value)} />
          </Field>
          <Field label="To" hint="UTC">
            <input className={fieldClass} type="datetime-local" value={draft.to} onChange={(change) => update('to', change.target.value)} />
          </Field>
          <Field label="Min price">
            <input className={fieldClass} type="number" min="0" step="0.01" value={draft.minPrice} onChange={(change) => update('minPrice', change.target.value)} />
          </Field>
          <Field label="Max price">
            <input className={fieldClass} type="number" min="0" step="0.01" value={draft.maxPrice} onChange={(change) => update('maxPrice', change.target.value)} />
          </Field>
          <div className="md:col-span-2">
            <p className="mb-2 text-[11px] font-medium uppercase tracking-[0.22em] text-ink/50">Category</p>
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={() => update('category', '')} className={`rounded-full px-4 py-2 text-sm ${draft.category === '' ? 'bg-ink text-paper' : 'bg-paper-2 text-ink'}`}>Any</button>
              {CATEGORIES.map((category) => (
                <button
                  key={category.id}
                  type="button"
                  onClick={() => update('category', category.id)}
                  className={`rounded-full px-4 py-2 text-sm ${draft.category === category.id ? 'bg-ink text-paper' : 'bg-paper-2 text-ink'}`}
                >
                  {category.label}
                </button>
              ))}
            </div>
          </div>
        </div>
        <div className="mt-5 flex flex-wrap gap-3">
          <Button type="submit">Search the bill</Button>
          <Button
            type="button"
            variant="quiet"
            onClick={() => {
              setDraft(blank);
              setApplied(null);
            }}
          >
            Upcoming only
          </Button>
        </div>
      </form>

      <div className="mb-5 flex items-end justify-between gap-4">
        <p className="text-sm text-mist">
          {searching ? 'Matching the bill' : 'Coming up'} · {loading ? '…' : events.length}
        </p>
        <p className="text-xs text-mist/80">Times are UTC, the same clock the doors use.</p>
      </div>

      {searching ? (
        <p className="mb-5 text-sm text-mist">Search keeps nights that have already started. Those Book buttons stay closed.</p>
      ) : null}
      {error ? <div className="mb-5"><Banner>{error}</Banner></div> : null}
      {loading && events.length === 0 ? <TicketsSkeleton /> : null}
      {!loading && !error && events.length === 0 ? (
        <EmptyState
          kicker="Quiet house"
          title={searching ? 'Nothing on that bill.' : 'No upcoming nights.'}
          body={searching ? 'Widen the name, the venue, the dates, or the price.' : 'When the desk adds a future night, it will take a place here.'}
        />
      ) : null}
      <div className="space-y-4">
        {events.map((event, index) => (
          <EventCard key={event.id} event={event} index={index} onBook={setBooking} />
        ))}
      </div>
      {booking ? (
        <BookSheet
          event={events.find((item) => item.id === booking.id) ?? booking}
          onClose={() => setBooking(null)}
          onBooked={() => setReloadKey((value) => value + 1)}
        />
      ) : null}
    </div>
  );
}
