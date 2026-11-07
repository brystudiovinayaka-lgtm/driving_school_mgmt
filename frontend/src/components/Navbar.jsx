import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <header className="navbar">
      <div className="navbar-brand">
        <span className="logo-dot" />
        DriveTrack <span className="brand-accent">Pro</span>
      </div>
      {user && (
        <div className="navbar-user">
          <div className="navbar-user-info">
            <span className="navbar-user-name">{user.fullName}</span>
            <span className={`role-badge role-${user.role.toLowerCase()}`}>{user.role}{user.staffType ? ` · ${user.staffType}` : ''}</span>
          </div>
          <button className="btn btn-ghost" onClick={handleLogout}>Logout</button>
        </div>
      )}
    </header>
  );
}
