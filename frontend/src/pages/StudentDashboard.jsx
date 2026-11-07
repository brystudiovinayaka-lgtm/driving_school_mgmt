import { useEffect, useState } from 'react';
import client from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';

export default function StudentDashboard() {
  const { user } = useAuth();
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    client.get('/attendance/me')
      .then((res) => setHistory(res.data))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  const todayRecord = history.find((h) => h.date === new Date().toISOString().slice(0, 10));

  return (
    <div className="app-shell">
      <Navbar />
      <main className="page-content">
        <h2 className="page-title">Welcome, {user.fullName}</h2>
        <p className="page-subtitle">Class schedule: {user.shiftStart} – {user.shiftEnd}</p>

        <div className="card status-card">
          <h3>Today's Attendance</h3>
          {todayRecord ? (
            <div className="status-row">
              <span className={`status-pill status-${todayRecord.status.toLowerCase()}`}>
                {todayRecord.status.replaceAll('_', ' ')}
              </span>
              <span>Marked at {new Date(todayRecord.checkInTime).toLocaleTimeString()}</span>
            </div>
          ) : (
            <p className="muted">Not marked yet today. Verifying your daily OTP at login automatically marks your class attendance.</p>
          )}
        </div>

        <div className="card">
          <h3>Attendance History</h3>
          {loading && <p className="muted">Loading...</p>}
          {error && <div className="form-error">{error}</div>}
          {!loading && history.length === 0 && <p className="muted">No attendance records yet.</p>}
          {history.length > 0 && (
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Status</th>
                  <th>Marked At</th>
                </tr>
              </thead>
              <tbody>
                {history.map((h) => (
                  <tr key={h.id}>
                    <td>{h.date}</td>
                    <td><span className={`status-pill status-${h.status.toLowerCase()}`}>{h.status.replaceAll('_', ' ')}</span></td>
                    <td>{h.checkInTime ? new Date(h.checkInTime).toLocaleTimeString() : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </main>
    </div>
  );
}
