export function Field({ label, hint, error, children }) {
  return (
    <label className="block">
      <span className="mb-2 flex items-baseline justify-between gap-3">
        <span className="text-[11px] font-medium uppercase tracking-[0.22em] text-ink/50">{label}</span>
        {hint ? <span className="text-[11px] text-ink/40">{hint}</span> : null}
      </span>
      {children}
      {error ? <span className="mt-1.5 block text-sm text-ember">{error}</span> : null}
    </label>
  );
}

export const fieldClass = 'w-full rounded-2xl border border-ink/10 bg-white px-4 py-3 text-[15px] text-ink outline-none transition placeholder:text-ink/30 focus:border-ember';

export function Button({ variant = 'ember', className = '', ...props }) {
  const styles = {
    ember: 'bg-ember text-white hover:bg-[#ff684c]',
    ink: 'bg-ink text-paper hover:bg-ink-2',
    ghost: 'border border-white/15 bg-transparent text-paper hover:border-white/40',
    quiet: 'bg-paper-2 text-ink hover:bg-white',
    gold: 'bg-gold text-ink hover:bg-[#f0d7a2]',
  };
  return (
    <button
      className={`inline-flex items-center justify-center gap-2 rounded-full px-5 py-2.5 text-sm font-medium tracking-wide transition disabled:cursor-not-allowed disabled:opacity-40 ${styles[variant]} ${className}`}
      {...props}
    />
  );
}

export function Banner({ tone = 'ember', children }) {
  const tones = {
    ember: 'border-ember/40 bg-ember/15 text-paper',
    gold: 'border-gold/30 bg-gold/10 text-gold',
  };
  return <div className={`rounded-2xl border px-4 py-3 text-sm ${tones[tone]}`}>{children}</div>;
}

export function TicketsSkeleton() {
  return (
    <div className="space-y-4" aria-hidden="true">
      {[0, 1, 2].map((item) => (
        <div key={item} className="h-40 animate-pulse rounded-[1.6rem] bg-white/10" />
      ))}
    </div>
  );
}

export function EmptyState({ kicker, title, body, action }) {
  return (
    <div className="rounded-[1.8rem] border border-dashed border-white/15 px-6 py-16 text-center">
      <svg viewBox="0 0 120 64" className="mx-auto mb-6 h-16 text-gold" fill="none" stroke="currentColor" strokeWidth="1.4" aria-hidden="true">
        <rect x="4" y="8" width="112" height="48" rx="10" />
        <path d="M38 8v48" strokeDasharray="3 4" />
        <circle cx="38" cy="8" r="4" fill="#110e0c" />
        <circle cx="38" cy="56" r="4" fill="#110e0c" />
      </svg>
      {kicker ? <p className="text-[11px] uppercase tracking-[0.32em] text-gold">{kicker}</p> : null}
      <h2 className="mt-3 font-display text-4xl text-paper">{title}</h2>
      <p className="mx-auto mt-3 max-w-md text-mist">{body}</p>
      {action ? <div className="mt-6">{action}</div> : null}
    </div>
  );
}
