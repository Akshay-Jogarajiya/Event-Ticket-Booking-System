import { useEffect, useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ApiError, api, errorText } from '../api';
import { useAuth } from '../auth';
import { Button, Field, fieldClass } from '../components/ui';

const TICKER = ['Concert', 'Theatre', 'Sports', 'Conference', 'Live nights', 'Open seats'];

export default function Gate() {
  const { token, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    document.title = 'Enter · Marquee';
  }, []);

  if (token) return <Navigate to="/" replace />;

  function update(key, value) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setMessage('');
    setErrors({});
    const path = mode === 'register' ? '/api/auth/register' : '/api/auth/login';
    const body = mode === 'register'
      ? { fullName: form.fullName.trim(), email: form.email.trim(), password: form.password }
      : { email: form.email.trim(), password: form.password };
    try {
      const auth = await api(path, { method: 'POST', body });
      login(auth);
      navigate(location.state?.from || '/', { replace: true });
    } catch (cause) {
      if (cause instanceof ApiError) setErrors(cause.fieldErrors || {});
      setMessage(errorText(cause));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="grid min-h-screen min-[720px]:grid-cols-[1.08fr_0.92fr]">
      <section className="relative flex min-h-[46vh] min-w-0 flex-col justify-between overflow-x-hidden px-6 py-8 sm:px-10 sm:py-10 min-[720px]:min-h-screen">
        <div className="grain" aria-hidden="true" />
        <div className="relative flex items-center justify-between">
          <p className="font-display text-2xl">Marquee<span className="text-ember">.</span></p>
          <p className="text-[11px] tracking-[0.35em] text-mist">EST. TONIGHT</p>
        </div>
        <div className="relative py-10">
          <p className="text-[11px] tracking-[0.42em] text-gold">A HOUSE FOR LIVE NIGHTS</p>
          <h1 className="mt-4 max-w-xl font-display text-[clamp(3.3rem,5.6vw,8rem)] leading-[0.84] tracking-tight">
            Take your seat.
          </h1>
          <p className="mt-6 max-w-md text-lg font-light leading-relaxed text-paper/75">
            Concerts, theatre, sport, and the long conferences worth staying awake for. Prices are stamped when you book.
          </p>
        </div>
        <div className="relative w-full overflow-hidden border-y border-white/10 py-3">
          <div className="drift flex w-max gap-10 text-[11px] tracking-[0.42em] text-mist uppercase">
            {[...TICKER, ...TICKER].map((word, index) => (
              <span key={`${word}-${index}`}>{word}</span>
            ))}
          </div>
        </div>
      </section>

      <section className="flex items-center bg-paper px-6 py-12 text-ink sm:px-12">
        <div className="mx-auto w-full max-w-md">
          <p className="text-[11px] uppercase tracking-[0.32em] text-ink/45">{mode === 'login' ? 'Welcome back' : 'First night'}</p>
          <h2 className="mt-2 font-display text-5xl leading-none">
            {mode === 'login' ? 'Sign in.' : 'Join the list.'}
          </h2>
          <form className="mt-8 space-y-5" onSubmit={submit}>
            {mode === 'register' && (
              <Field label="Full name" error={errors.fullName}>
                <input className={fieldClass} autoComplete="name" value={form.fullName} onChange={(change) => update('fullName', change.target.value)} required maxLength={120} />
              </Field>
            )}
            <Field label="Email" error={errors.email}>
              <input className={fieldClass} type="email" autoComplete="email" value={form.email} onChange={(change) => update('email', change.target.value)} required />
            </Field>
            <Field label="Password" hint="8 or more characters" error={errors.password}>
              <input className={fieldClass} type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} value={form.password} onChange={(change) => update('password', change.target.value)} required minLength={8} maxLength={72} />
            </Field>
            {message ? <p className="text-sm text-ember">{message}</p> : null}
            <Button type="submit" className="w-full" disabled={busy}>
              {busy ? 'One moment…' : mode === 'login' ? 'Enter the house' : 'Create my seat'}
            </Button>
          </form>
          <button
            type="button"
            className="mt-6 text-sm text-ink/60 underline decoration-ink/20 underline-offset-4 hover:text-ink"
            onClick={() => {
              setMode((current) => (current === 'login' ? 'register' : 'login'));
              setMessage('');
              setErrors({});
            }}
          >
            {mode === 'login' ? 'New here? Take a name on the door.' : 'Already on the list? Sign in.'}
          </button>
          <p className="mt-10 text-xs leading-relaxed text-ink/40">
            Local house desk: admin@eventbooking.com · Admin@12345
          </p>
        </div>
      </section>
    </div>
  );
}
