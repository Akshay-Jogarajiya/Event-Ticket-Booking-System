import { useEffect, useState } from 'react';
import { errorText, withSeconds } from '../api';
import { useAuth, useAuthedApi } from '../auth';
import { CATEGORIES, categoryOf } from '../catalog';
import { formatWhen, hasStarted, money } from '../format';
import { Banner, Button, EmptyState, Field, TicketsSkeleton, fieldClass } from '../components/ui';

const emptyForm = {
  eventCode: '',
  name: '',
  venue: '',
  category: 'CONCERT',
  eventDateTime: '',
  ticketPrice: '',
  seatsAvailable: '100',
};

function fromEvent(event) {
  return {
    eventCode: event.eventCode,
    name: event.name,
    venue: event.venue,
    category: event.category,
    eventDateTime: event.eventDateTime?.slice(0, 16) ?? '',
    ticketPrice: String(event.ticketPrice),
    seatsAvailable: String(event.seatsAvailable),
  };
}

export default function AdminPage() {
  const { user, token } = useAuth();
  const call = useAuthedApi();
  const [events, setEvents] = useState([]);
  const [loaded, setLoaded] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [editor, setEditor] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [fieldErrors, setFieldErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const [confirmId, setConfirmId] = useState(null);
  const [seatFor, setSeatFor] = useState(null);
  const [seatCount, setSeatCount] = useState('10');

  useEffect(() => {
    document.title = 'House desk · Marquee';
  }, []);

  useEffect(() => {
    if (!token || user?.role !== 'ADMIN') return undefined;
    let ignore = false;
    setLoading(true);
    call('/api/events/search')
      .then((data) => {
        if (!ignore) {
          setEvents(data);
          setLoaded(true);
          setError('');
        }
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
  }, [token, user, call, notice]);

  if (user?.role !== 'ADMIN') {
    return (
      <EmptyState
        kicker="Closed door"
        title="This desk is for the house."
        body="Guest accounts can book and cancel their own seats. Event changes stay with an admin."
      />
    );
  }

  function openCreate() {
    setEditor('new');
    setForm(emptyForm);
    setFieldErrors({});
    setError('');
  }

  function openEdit(event) {
    setEditor(event);
    setForm(fromEvent(event));
    setFieldErrors({});
    setError('');
  }

  function update(key, value) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function save(submitEvent) {
    submitEvent.preventDefault();
    setBusy(true);
    setError('');
    setFieldErrors({});
    try {
      let seats = Number(form.seatsAvailable);
      if (editor?.id) {
        const latest = await call('/api/events/search');
        const current = latest.find((item) => item.id === editor.id);
        if (!current) throw new Error('That night is no longer on the bill.');
        seats = current.seatsAvailable;
      }
      const body = {
        eventCode: form.eventCode.trim(),
        name: form.name.trim(),
        venue: form.venue.trim(),
        category: form.category,
        eventDateTime: withSeconds(form.eventDateTime),
        ticketPrice: form.ticketPrice.trim(),
        seatsAvailable: seats,
      };
      if (editor === 'new') {
        await call('/api/events', { method: 'POST', body });
        setNotice(`Added ${body.name}.`);
      } else {
        await call(`/api/events/${editor.id}`, { method: 'PUT', body });
        setNotice(`Updated ${body.name}.`);
      }
      setEditor(null);
    } catch (cause) {
      setFieldErrors(cause.fieldErrors || {});
      setError(errorText(cause));
    } finally {
      setBusy(false);
    }
  }

  async function remove(event) {
    setBusy(true);
    setError('');
    try {
      await call(`/api/events/${event.id}`, { method: 'DELETE' });
      setNotice(`Removed ${event.name}.`);
      setConfirmId(null);
      if (editor?.id === event.id) setEditor(null);
    } catch (cause) {
      setError(errorText(cause));
    } finally {
      setBusy(false);
    }
  }

  async function addSeats(event) {
    const seats = Number(seatCount);
    if (!Number.isInteger(seats) || seats < 1) {
      setError('Add at least one seat.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      await call(`/api/events/${event.id}/add-seats`, { method: 'POST', body: { seats } });
      setNotice(`Opened ${seats} more seats for ${event.name}.`);
      setSeatFor(null);
    } catch (cause) {
      setError(errorText(cause));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-[11px] uppercase tracking-[0.38em] text-gold">House desk</p>
          <h1 className="mt-3 font-display text-5xl leading-none sm:text-7xl">Run the bill.</h1>
        </div>
        <Button type="button" onClick={openCreate}>New night</Button>
      </div>
      <p className="mt-4 max-w-2xl text-mist">Add a night, correct the printing, or open more seats. Seats already sold are left alone when you edit the rest of the bill.</p>

      <div className="mt-8 space-y-4">
        {notice ? <Banner tone="gold">{notice}</Banner> : null}
        {error && !editor ? <Banner>{error}</Banner> : null}
      </div>

      {editor ? (
        <form onSubmit={save} className="mt-6 rounded-[1.6rem] bg-paper p-5 text-ink sm:p-7">
          <div className="flex items-start justify-between gap-4">
            <h2 className="font-display text-4xl">{editor === 'new' ? 'New night' : 'Revise the night'}</h2>
            <button type="button" className="text-sm text-ink/50" onClick={() => setEditor(null)}>Close</button>
          </div>
          <div className="mt-6 grid gap-4 md:grid-cols-2">
            <Field label="Event code" hint="Letters, digits, _ -" error={fieldErrors.eventCode}>
              <input className={fieldClass} value={form.eventCode} onChange={(change) => update('eventCode', change.target.value)} required maxLength={50} />
            </Field>
            <Field label="Category" error={fieldErrors.category}>
              <select className={fieldClass} value={form.category} onChange={(change) => update('category', change.target.value)}>
                {CATEGORIES.map((category) => <option key={category.id} value={category.id}>{category.label}</option>)}
              </select>
            </Field>
            <Field label="Name" error={fieldErrors.name}>
              <input className={fieldClass} value={form.name} onChange={(change) => update('name', change.target.value)} required maxLength={200} />
            </Field>
            <Field label="Venue" error={fieldErrors.venue}>
              <input className={fieldClass} value={form.venue} onChange={(change) => update('venue', change.target.value)} required maxLength={200} />
            </Field>
            <Field label="Doors" hint="UTC" error={fieldErrors.eventDateTime}>
              <input className={fieldClass} type="datetime-local" value={form.eventDateTime} onChange={(change) => update('eventDateTime', change.target.value)} required />
            </Field>
            <Field label="Ticket price" error={fieldErrors.ticketPrice}>
              <input className={fieldClass} type="number" min="0.01" step="0.01" value={form.ticketPrice} onChange={(change) => update('ticketPrice', change.target.value)} required />
            </Field>
            {editor === 'new' ? (
              <Field label="Opening seats" error={fieldErrors.seatsAvailable}>
                <input className={fieldClass} type="number" min="0" step="1" value={form.seatsAvailable} onChange={(change) => update('seatsAvailable', change.target.value)} required />
              </Field>
            ) : (
              <div className="rounded-2xl bg-paper-2 px-4 py-3 text-sm">
                <p className="text-[11px] uppercase tracking-[0.2em] text-ink/45">Open seats</p>
                <p className="mt-1 font-display text-3xl">{editor.seatsAvailable}</p>
                <p className="mt-1 text-ink/55">Use “Add seats” on the row. Saving this form will not put the count backwards.</p>
              </div>
            )}
          </div>
          {error ? <p className="mt-4 text-sm text-ember">{error}</p> : null}
          <div className="mt-6 flex gap-3">
            <Button type="submit" disabled={busy}>{busy ? 'Saving…' : editor === 'new' ? 'Publish night' : 'Save changes'}</Button>
            <Button type="button" variant="quiet" onClick={() => setEditor(null)}>Discard</Button>
          </div>
        </form>
      ) : null}

      <div className="mt-8 space-y-3">
        {loading && events.length === 0 ? <TicketsSkeleton /> : null}
        {!loading && loaded && events.length === 0 ? (
          <EmptyState kicker="Blank bill" title="No nights yet." body="Publish the first one from the desk." />
        ) : null}
        {events.map((event) => {
          const category = categoryOf(event.category);
          const started = hasStarted(event.eventDateTime);
          return (
            <article key={event.id} className="rounded-[1.4rem] bg-paper px-4 py-4 text-ink sm:px-5">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="flex min-w-0 items-center gap-4">
                  <span className={`h-12 w-1.5 rounded-full ${category.bar}`} aria-hidden="true" />
                  <div className="min-w-0">
                    <p className="font-mono text-[11px] tracking-[0.22em] text-ink/45">{event.eventCode} · {category.label}</p>
                    <h2 className="truncate font-display text-2xl">{event.name}</h2>
                    <p className="text-sm text-ink/60">{event.venue} · {formatWhen(event.eventDateTime)}</p>
                  </div>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="mr-2 text-sm text-ink/60">{money(event.ticketPrice)} · {event.seatsAvailable} open{started ? ' · started' : ''}</span>
                  <Button type="button" variant="quiet" onClick={() => openEdit(event)}>Edit</Button>
                  <Button type="button" variant="quiet" onClick={() => { setSeatFor(event.id); setSeatCount('10'); }}>Add seats</Button>
                  <Button type="button" variant="ink" onClick={() => setConfirmId(event.id)}>Delete</Button>
                </div>
              </div>
              {seatFor === event.id ? (
                <div className="mt-4 flex flex-wrap items-end gap-3 border-t border-dashed border-ink/15 pt-4">
                  <label className="text-sm">
                    <span className="mb-1 block text-[11px] uppercase tracking-[0.18em] text-ink/45">Seats to open</span>
                    <input className={`${fieldClass} w-28`} type="number" min="1" step="1" value={seatCount} onChange={(change) => setSeatCount(change.target.value)} />
                  </label>
                  <Button type="button" disabled={busy} onClick={() => addSeats(event)}>Release seats</Button>
                  <Button type="button" variant="quiet" onClick={() => setSeatFor(null)}>Close</Button>
                </div>
              ) : null}
              {confirmId === event.id ? (
                <div className="mt-4 flex flex-wrap items-center gap-3 border-t border-dashed border-ink/15 pt-4 text-sm">
                  <span>Delete {event.name}? Nights with bookings stay on the bill.</span>
                  <Button type="button" disabled={busy} onClick={() => remove(event)}>Delete night</Button>
                  <Button type="button" variant="quiet" onClick={() => setConfirmId(null)}>Keep</Button>
                </div>
              ) : null}
            </article>
          );
        })}
      </div>
    </div>
  );
}
