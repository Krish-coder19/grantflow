/*
 * ======================================================================
 * FILE: Layout.jsx
 * The page frame shown after login: left sidebar (menu for the user's role), top bar
 * (menu button for mobile, notifications bell with unread count, user name, Log out)
 * and the footer. The current page is rendered where <Outlet/> is.
 * ======================================================================
 */
import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import api from '../api/client.js';
import { ROLE_LABELS, useAuth } from '../auth/AuthContext.jsx';
import { navFor } from './nav.js';

// Layout component used by App.jsx for all logged-in routes.
export default function Layout() {
  const { user, logout } = useAuth();
  const [unread, setUnread] = useState(0);
  const [menuOpen, setMenuOpen] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  // Loads the unread notification count now, on every page change and every 30 seconds.
  useEffect(() => {
    let alive = true;
    const load = () =>
      api.get('/notifications/unread-count').then((r) => alive && setUnread(r.data.count)).catch(() => {});
    load();
    const t = setInterval(load, 30000);
    return () => {
      alive = false;
      clearInterval(t);
    };
  }, [location.pathname]);

  // Closes the mobile menu after navigating.
  useEffect(() => setMenuOpen(false), [location.pathname]);

  // Logs out and goes to the login page.
  const doLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="shell">
      <aside className={`sidebar ${menuOpen ? 'open' : ''}`}>
        <div className="sidebar-logo">
          <img src="/lnmiit-logo.png" alt="LNMIIT" />
        </div>
        <div className="brand">
          <span className="brand-mark">G</span>
          <span>GrantFlow</span>
        </div>
        <nav>
          {navFor(user.role).map((item) => (
            <NavLink key={item.to} to={item.to} end={item.end} className="nav-link">
              {item.label}
              {item.to === '/notifications' && unread > 0 && <span className="nav-count">{unread}</span>}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">Signed in as {ROLE_LABELS[user.role]}</div>
      </aside>
      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-btn" onClick={() => setMenuOpen((o) => !o)} aria-label="Menu">
            ☰
          </button>
          <div className="topbar-spacer" />
          <NavLink to="/notifications" className="bell" aria-label="Notifications">
            🔔{unread > 0 && <span className="bell-count">{unread}</span>}
          </NavLink>
          <NavLink to="/profile" className="who">
            <span className="who-name">{user.name}</span>
            <span className="who-role">{ROLE_LABELS[user.role]}</span>
          </NavLink>
          <button className="btn btn-ghost" onClick={doLogout}>
            Log out
          </button>
        </header>
        <main className="content">
          <Outlet />
        </main>
        <footer className="app-footer">
          <span><strong>GrantFlow</strong> · Seed Grant Management System · The LNM Institute of Information Technology, Jaipur</span>
          <span>CS314 Software Development Lab · Team T084</span>
        </footer>
      </div>
    </div>
  );
}
