import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import client from '../api/client';

export default function Login() {
  const [phone, setPhone] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await client.post('/auth/request-otp', { phone });
      navigate('/verify-otp', { state: { phone, devOtp: res.data.devOtp, expiryMinutes: res.data.expiryMinutes } });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-brand">
          <span className="logo-dot logo-dot-lg" />
          <h1>Vinayaka DriveTrack</h1>
        </div>
        <p className="auth-subtitle">Driving School Attendance Management System</p>

        <form onSubmit={handleSubmit} className="auth-form">
          <label htmlFor="phone">Registered Phone Number</label>
          <input
            id="phone"
            type="tel"
            placeholder="e.g. 9000000001"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            required
          />
          {error && <div className="form-error">{error}</div>}
          <button className="btn btn-primary btn-block" type="submit" disabled={loading}>
            {loading ? 'Sending OTP...' : 'Send OTP'}
          </button>
        </form>

        <div className="demo-hint">
          <strong>Demo accounts</strong> (seeded automatically):
          <ul>
            <li><code>9000000001</code> — Admin</li>
            <li><code>9000000002</code> — Driver (Staff)</li>
            <li><code>9000000003</code> — Instructor (Staff)</li>
            <li><code>9000000004</code> — Office Staff</li>
            <li><code>9000000005</code> / <code>9000000006</code> — Students</li>
          </ul>
        </div>
      </div>
    </div>
  );
}