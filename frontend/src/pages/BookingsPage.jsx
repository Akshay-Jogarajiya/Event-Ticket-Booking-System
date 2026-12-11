import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { errorText } from '../api';
import { useAuth, useAuthedApi } from '../auth';
import { formatWhen, hasStarted, money } from '../format';
import { Banner, Button, EmptyState, TicketsSkeleton } from '../components/ui';

export default function BookingsPage() {
  const { token } = useAuth();
  const call = useAuthedApi();
  const [bookings, setBookings] = useState([]);
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [pendingId, setPendingId] = useState(null);
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    document.title = 'My bookings · Marquee';
  }, []);

  useEffect(() => {
    if (!token) return undefined;
    let ignore = false;
    setLoading(true);
    setError('');
    Promise.all([call('/api/bookings/me'), call('/api/events/search')])
      .then(([mine, all]) => {
        if (ignore) return;
        setBookings(mine);
        setEvents(all);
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
  }, [token, call, notice]);

  const byId = new Map(events.map((event) => [event.id, event]));

  async function cancel(booking) {
    setBusyId(booking.id);
    setError('');
    try {
      await call(`/api/bookings/${booking.id}/cancel`, { method: 'POST' });
      setNotice(`Returned the seats for ${booking.eventName}.`);
      setPendingId(null);
    } catch (cause) {
      setError(errorText(cause));
      setNotice('');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div>
      <p className="text-[11px] uppercase tracking-[0.38em] text-gold">Your tickets</p>
      <h1 className="mt-3 font-display text-5xl leading-none sm:text-7xl">What you are holding.</h1>
      <p className="mt-4 max-w-xl text-mist">Cancel only while the night is still ahead. A cancelled ticket returns its seats to the house.</p>

      <div className="mt-8 space-y-4">
        {notice ? <Banner tone="gold">{notice}</Banner> : null}
        {error ? <Banner>{error}</Banner> : null}
        {loading && bookings.length === 0 ? <TicketsSkeleton /> : null}
        {!loading && !error && bookings.length === 0 ? (
          <EmptyState
            kicker="Nothing held"
            title="Your pocket is empty."
            body="The house list is where a night becomes a ticket."
            action={<Link to="/" className="rounded-full bg-ember px-5 py-2.5 text-sm text-white">Browse upcoming nights</Link>}
          />
        ) : null}
        {bookings.map((booking) => {
          const event = byId.get(booking.eventId);
          const cancellable = booking.status === 'CONFIRMED' && event && !hasStarted(event.eventDateTime);
          const started = event && hasStarted(event.eventDateTime);
          return (
            <article key={booking.id} className={`rounded-[1.6rem] bg-paper px-5 py-5 text-ink sm:px-7 ${booking.status === 'CANCELLED' ? 'opacity-70' : ''}`}>
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="font-mono text-[11px] tracking-[0.24em] text-ink/45">{booking.eventCode} · MQ-{String(booking.id).padStart(4, '0')}</p>
                  <h2 className="mt-1 font-display text-3xl leading-none sm:text-4xl">{booking.eventName}</h2>
                  <p className="mt-3 text-sm text-ink/65">
                    {booking.tickets} {booking.tickets === 1 ? 'seat' : 'seats'} · booked {formatWhen(booking.bookedAt)}
                  </p>
                  {event ? <p className="mt-1 text-sm text-ink/65">Doors {formatWhen(event.eventDateTime)} · {event.venue}</p> : null}
                </div>
                <div className="text-left sm:text-right">
                  <p className="font-display text-3xl">{money(booking.totalPrice)}</p>
                  <p className={`mt-1 text-[11px] uppercase tracking-[0.2em] ${booking.status === 'CONFIRMED' ? 'text-pine' : 'text-ink/45'}`}>{booking.status === 'CONFIRMED' ? 'Confirmed' : 'Cancelled'}</p>
                </div>
              </div>
              <div className="mt-5 flex flex-wrap items-center justify-between gap-3 border-t border-dashed border-ink/15 pt-4">
                {booking.cancelledAt ? <p className="text-sm text-ink/55">Cancelled {formatWhen(booking.cancelledAt)}</p> : <p className="text-sm text-ink/55">{started ? 'The night has started, so this ticket stays.' : 'Price locked at booking.'}</p>}
                {cancellable && pendingId !== booking.id ? (
                  <Button type="button" variant="ink" onClick={() => setPendingId(booking.id)}>Cancel</Button>
                ) : null}
                {cancellable && pendingId === booking.id ? (
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm">Return these seats?</span>
                    <Button type="button" onClick={() => cancel(booking)} disabled={busyId === booking.id}>{busyId === booking.id ? 'Returning…' : 'Yes, cancel'}</Button>
                    <Button type="button" variant="quiet" onClick={() => setPendingId(null)}>Keep</Button>
                  </div>
                ) : null}
              </div>
            </article>
          );
        })}
      </div>
    </div>
  );
}
