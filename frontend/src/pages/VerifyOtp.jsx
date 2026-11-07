import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import client from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function VerifyOtp() {
  const location = useLocation();
  const navigate = useNavigate();
  const { login } = useAuth();

  const phone = location.state?.phone;
  const devOtp = location.state?.devOtp;
  const expiryMinutes = location.state?.expiryMinutes;

  const [otp, setOtp] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!phone) {
      navigate('/login', { replace: true });
    }
  }, [phone, navigate]);

  if (!phone) {
    return <div className="page-loading">Redirecting...</div>;
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await client.post('/auth/verify-otp', { phone, otp });
      login(res.data.token, res.data.user);
      const role = res.data.user.role;
      if (role === 'ADMIN') {
        navigate('/admin');
      } else if (role === 'STAFF') {
        navigate('/staff');
      } else {
        navigate('/login', { replace: true });
      }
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
          <h1>Verify OTP</h1>
        </div>
        <p className="auth-subtitle">
          Enter the {expiryMinutes ? `${expiryMinutes}-minute` : ''} one-time code sent to <strong>{phone}</strong>
        </p>

        {devOtp && (
          <div className="dev-otp-banner">
            <strong>Dev mode:</strong> No SMS provider is configured locally, so here's your OTP: <span className="otp-code">{devOtp}</span>
            <div className="dev-otp-note">(In production this is delivered via SMS/WhatsApp only — see <code>app.otp.expose-in-response</code> in application.yml)</div>
          </div>
        )}

        <form onSubmit={handleSubmit} className="auth-form">
          <label htmlFor="otp">6-digit OTP</label>
          <input
            id="otp"
            type="text"
            inputMode="numeric"
            maxLength={6}
            placeholder="••••••"
            value={otp}
            onChange={(e) => setOtp(e.target.value)}
            required
            autoFocus
          />
          {error && <div className="form-error">{error}</div>}
          <button className="btn btn-primary btn-block" type="submit" disabled={loading}>
            {loading ? 'Verifying...' : 'Verify & Login'}
          </button>
          <button type="button" className="btn btn-link" onClick={() => navigate('/login')}>
            &larr; Use a different phone number
          </button>
        </form>
      </div>
    </div>
  );
}