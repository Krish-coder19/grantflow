/*
 * ======================================================================
 * FILE: main.jsx
 * Frontend entry point (loaded by index.html). Renders the React app into <div id="root">:
 *   StrictMode  -> extra development warnings
 *   BrowserRouter -> enables page URLs like /applications/APP-2026-0001
 *   AuthProvider  -> makes the logged-in user available to every page (useAuth())
 *   App           -> the route table
 * Also imports the global stylesheet styles.css.
 * ======================================================================
 */
import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App.jsx';
import { AuthProvider } from './auth/AuthContext.jsx';
import './styles.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <App />
      </AuthProvider>
    </BrowserRouter>
  </React.StrictMode>
);
