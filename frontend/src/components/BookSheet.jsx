import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { errorText } from '../api';
import { useAuthedApi } from '../auth';
import { formatWhen, lineTotal, money } from '../format';
import { Button } from './ui';

export default function BookSheet({ event, onClose, onBooked }) {
  const call = useAuthedApi();
  const [tickets, setTickets] = useState(1);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(null);
  const max = Math.max(event.seatsAvailable || 1, 1);

  useEffect(() => {
    setTickets((current) => Math.min(Math.max(current, 1), max));
  }, [max]);

  useEffect(() => {
    const onKey = (keyboard) => {
      if (keyboard.key === 'Escape') onClose();
    };
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', onKey);
    return () => {
      document.body.style.overflow = '';
      window.removeEventListener('keydown', onKey);
    };
  }, [onClose]);

  function setCount(next) {
    const value = Number(next);
    if (Number.isNaN(value)) return;
    setTickets(Math.min(max, Math.max(1, value)));
  }

  async function submit(formEvent) {
    formEvent.preventDefault();
    setBusy(true);
    setError('');
    try {
      const booking = await call(`/api/events/${event.id}/book`, {
        method: 'POST',
        body: { tickets },
      });
      setDone(booking);
      onBooked();
    } catch (cause) {
      setError(errorText(cause));
      onBooked();
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="fixed inset-0 z-40 grid place-items-end bg-ink/70 p-3 backdrop-blur-sm sm:place-items-center" onMouseDown={onClose}>
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="book-title"
        className="rise w-full max-w-lg rounded-[1.8rem] bg-paper p-6 text-ink shadow-2xl sm:p-8"
        onMouseDown={(click) => click.stopPropagation()}
      >
        {done ? (
          <div>
            <p className="text-[11px] uppercase tracking-[0.32em] text-ember">Confirmed</p>
            <h2 id="book-title" className="mt-2 font-display text-5xl leading-none">You are in.</h2>
            <p className="mt-4 text-ink/70">
              {done.tickets} {done.tickets === 1 ? 'seat' : 'seats'} for {done.eventName}. The price is locked at {money(done.totalPrice)}.
            </p>
            <p className="mt-2 font-mono text-xs tracking-[0.22em] text-ink/50">MQ-{String(done.id).padStart(4, '0')}</p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/bookings" className="rounded-full bg-ink px-5 py-2.5 text-sm text-paper" onClick={onClose}>
                See my bookings
              </Link>
              <Button type="button" variant="quiet" onClick={onClose}>Keep browsing</Button>
            </div>
          </div>
        ) : (
          <form onSubmit={submit}>
            <p className="font-mono text-[11px] tracking-[0.28em] text-ink/45">{event.eventCode}</p>
            <h2 id="book-title" className="mt-2 font-display text-4xl leading-none">{event.name}</h2>
            <p className="mt-3 text-sm text-ink/65">{formatWhen(event.eventDateTime)} · {event.venue}</p>
            <div className="mt-8 flex items-center justify-between rounded-3xl bg-paper-2 px-4 py-4">
              <div>
                <p className="text-[11px] uppercase tracking-[0.2em] text-ink/45">Seats</p>
                <p className="text-sm text-ink/60">{event.seatsAvailable} open</p>
              </div>
              <div className="flex items-center gap-2">
                <button type="button" className="h-10 w-10 rounded-full bg-white text-lg" onClick={() => setCount(tickets - 1)} disabled={tickets <= 1} aria-label="Fewer seats">–</button>
                <input
                  aria-label="Number of tickets"
                  className="w-14 bg-transparent text-center font-display text-3xl outline-none"
                  inputMode="numeric"
                  value={tickets}
                  onChange={(change) => setCount(change.target.value)}
                />
                <button type="button" className="h-10 w-10 rounded-full bg-ink text-lg text-paper" onClick={() => setCount(tickets + 1)} disabled={tickets >= event.seatsAvailable} aria-label="More seats">+</button>
              </div>
            </div>
            <div className="mt-6 flex items-end justify-between">
              <p className="text-sm text-ink/55">Charged at tonight’s printed price.</p>
              <p className="font-display text-4xl">{money(lineTotal(event.ticketPrice, tickets))}</p>
            </div>
            {error ? <p className="mt-4 text-sm text-ember">{error}</p> : null}
            <div className="mt-6 flex gap-3">
              <Button type="submit" className="flex-1" disabled={busy || tickets < 1}>{busy ? 'Holding seats…' : 'Confirm booking'}</Button>
              <Button type="button" variant="quiet" onClick={onClose}>Close</Button>
            </div>
          </form>
        )}
      </section>
    </div>
  );
}
