/*
 * ======================================================================
 * FILE: NotificationsPage.jsx
 * Notifications page (FR-038 to FR-042): lists the user's in-app notifications (newest
 * first); clicking one marks it as read; "Mark all read" marks everything.
 * ======================================================================
 */
import { useEffect, useState } from 'react';
import api, { errorOf } from '../api/client.js';
import { dateTime, Empty, ErrorBox, Loading, PageHeader } from '../components/ui.jsx';

/** In-app notifications (FR-038..042). */
// Notifications page component.
export default function NotificationsPage() {
  const [items, setItems] = useState(null);
  const [error, setError] = useState(null);

  // Loads GET /api/notifications.
  const load = () =>
    api.get('/notifications').then((r) => setItems(r.data)).catch((e) => setError(errorOf(e)));

  // Load once when the page opens.
  useEffect(() => {
    load();
  }, []);

  // Marks one notification as read (if it isn't already) and reloads.
  const read = async (n) => {
    if (n.isRead) return;
    await api.post(`/notifications/${n.notificationId}/read`);
    load();
  };

  // Marks all notifications as read and reloads.
  const readAll = async () => {
    await api.post('/notifications/read-all');
    load();
  };

  return (
    <div>
      <PageHeader
        title="Notifications"
        actions={<button className="btn" onClick={readAll}>Mark all as read</button>}
      />
      <ErrorBox error={error} />
      {!items ? (
        <Loading />
      ) : items.length === 0 ? (
        <Empty>No notifications yet.</Empty>
      ) : (
        <div className="card list">
          {items.map((n) => (
            <button key={n.notificationId} className={`list-row notif ${n.isRead ? '' : 'unread'}`} onClick={() => read(n)}>
              <span className="notif-dot" />
              <span className="notif-text">
                <span>{n.message}</span>
                <span className="muted small">
                  {n.type.replaceAll('_', ' ').toLowerCase()} · {dateTime(n.createdAt)}
                </span>
              </span>
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
