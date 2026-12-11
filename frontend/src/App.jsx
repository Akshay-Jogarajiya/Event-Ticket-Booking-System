import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth';
import Shell from './components/Shell';
import AdminPage from './pages/AdminPage';
import BookingsPage from './pages/BookingsPage';
import EventsPage from './pages/EventsPage';
import Gate from './pages/Gate';

function RequireAuth() {
  const { token } = useAuth();
  const location = useLocation();
  if (!token) return <Navigate to="/enter" replace state={{ from: location.pathname }} />;
  return <Shell />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/enter" element={<Gate />} />
      <Route element={<RequireAuth />}>
        <Route path="/" element={<EventsPage />} />
        <Route path="/bookings" element={<BookingsPage />} />
        <Route path="/desk" element={<AdminPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
