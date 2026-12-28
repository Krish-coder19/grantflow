/*
 * ======================================================================
 * FILE: AuthContext.jsx
 * React Context that holds the logged-in user for the whole app (useAuth()).
 * - On page load: if a token is in localStorage, call GET /api/auth/me to get the user;
 *   if that fails the token is removed (expired or revoked).
 * - login / register: call the backend, store the JWT in localStorage ("gf_token") and
 *   remember the user.
 * - logout: tell the backend to revoke the token, then forget it locally.
 * ROLE_LABELS: display names for the six roles.
 * ======================================================================
 */
import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import api from '../api/client.js';

// The shared context object.
const AuthContext = createContext(null);

// Provider component wrapped around the app in main.jsx.
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  // Loads the current user from the token (or marks "not logged in").
  const loadMe = useCallback(async () => {
    if (!localStorage.getItem('gf_token')) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const { data } = await api.get('/auth/me');
      setUser(data);
    } catch {
      localStorage.removeItem('gf_token');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  // Run loadMe once when the app starts.
  useEffect(() => {
    loadMe();
  }, [loadMe]);

  // Saves the token and user returned by login/register.
  const acceptLogin = (data) => {
    localStorage.setItem('gf_token', data.token);
    setUser(data.user);
  };

  // POST /auth/login with e-mail and password; returns the user.
  const login = async (email, password) => {
    const { data } = await api.post('/auth/login', { email, password });
    acceptLogin(data);
    return data.user;
  };

  // POST /auth/register with the registration form; returns the user.
  const register = async (form) => {
    const { data } = await api.post('/auth/register', form);
    acceptLogin(data);
    return data.user;
  };

  // POST /auth/logout (ignored if it fails), then clears the token and user.
  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      /* token may already be invalid */
    }
    localStorage.removeItem('gf_token');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, setUser, loading, login, register, logout, reload: loadMe }}>
      {children}
    </AuthContext.Provider>
  );
}

// Hook to read { user, login, logout, ... } in any component.
export function useAuth() {
  return useContext(AuthContext);
}

// Human-friendly role names shown in the UI.
export const ROLE_LABELS = {
  APPLICANT: 'Applicant',
  REVIEWER: 'Reviewer',
  ADMIN: 'Grant Administrator',
  FINANCE: 'Finance Officer',
  MENTOR: 'Faculty Mentor',
  MANAGEMENT: 'Institute Management',
};
