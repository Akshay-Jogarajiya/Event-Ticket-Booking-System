import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '../auth';

const links = [
  { to: '/', label: 'House list', end: true },
  { to: '/bookings', label: 'My bookings' },
];

export default function Shell() {
  const { user, logout } = useAuth();
  const first = user?.fullName?.split(' ')[0] || 'Guest';

  return (
    <>
      <div className="grain" aria-hidden="true" />
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-4 focus:z-50 focus:rounded-full focus:bg-paper focus:px-4 focus:py-2 focus:text-ink">
        Skip to content
      </a>
      <div className="relative z-10 mx-auto min-h-screen max-w-6xl px-4 pb-16 sm:px-6">
        <header className="sticky top-0 z-20 -mx-4 mb-10 border-b border-white/10 bg-ink/75 px-4 py-4 backdrop-blur-md sm:-mx-6 sm:px-6">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <NavLink to="/" className="font-display text-2xl tracking-tight text-paper">
              Marquee<span className="text-ember">.</span>
            </NavLink>
            <nav className="flex flex-wrap items-center gap-1 text-sm">
              {links.map((link) => (
                <NavLink
                  key={link.to}
                  to={link.to}
                  end={link.end}
                  className={({ isActive }) => `rounded-full px-4 py-2 transition ${isActive ? 'bg-paper text-ink' : 'text-mist hover:text-paper'}`}
                >
                  {link.label}
                </NavLink>
              ))}
              {user?.role === 'ADMIN' && (
                <NavLink
                  to="/desk"
                  className={({ isActive }) => `rounded-full px-4 py-2 transition ${isActive ? 'bg-gold text-ink' : 'text-gold hover:text-paper'}`}
                >
                  House desk
                </NavLink>
              )}
            </nav>
            <div className="flex items-center gap-3">
              <div className="text-right leading-tight">
                <p className="text-sm text-paper">{first}</p>
                <p className="text-[11px] uppercase tracking-[0.18em] text-mist">{user?.role === 'ADMIN' ? 'House' : 'Guest'}</p>
              </div>
              <button type="button" onClick={logout} className="rounded-full border border-white/15 px-4 py-2 text-sm text-paper transition hover:border-ember hover:text-ember">
                Sign out
              </button>
            </div>
          </div>
        </header>
        <main id="main">
          <Outlet />
        </main>
      </div>
    </>
  );
}
