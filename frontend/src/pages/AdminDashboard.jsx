import { useEffect, useState } from 'react';
import client from '../api/client';
import Navbar from '../components/Navbar';

const TABS = ['Overview', 'Users', 'Geofences', 'Live Attendance', 'Payroll', 'OTP Logs'];

export default function AdminDashboard() {
  const [tab, setTab] = useState('Overview');

  return (
    <div className="app-shell">
      <Navbar />
      <main className="page-content">
        <h2 className="page-title">Admin Dashboard</h2>
        <div className="tabs">
          {TABS.map((t) => <button key={t} className={`tab ${tab === t ? 'tab-active' : ''}`} onClick={() => setTab(t)}>{t}</button>)}
        </div>
        {tab === 'Overview' && <OverviewTab />}
        {tab === 'Users' && <UsersTab />}
        {tab === 'Geofences' && <GeofencesTab />}
        {tab === 'Live Attendance' && <LiveAttendanceTab />}
        {tab === 'Payroll' && <PayrollTab />}
        {tab === 'OTP Logs' && <OtpLogsTab />}
      </main>
    </div>
  );
}

function OverviewTab() {
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    client.get('/admin/dashboard-summary').then((res) => setSummary(res.data)).catch((err) => setError(err.message));
  }, []);

  if (error) return <div className="form-error">{error}</div>;
  if (!summary) return <p className="muted">Loading...</p>;

  return (
    <div className="stat-grid">
      <div className="card stat-card"><div className="stat-big">{summary.presentToday}</div><div className="muted">Present Today</div></div>
      <div className="card stat-card"><div className="stat-big">{summary.totalStaff}</div><div className="muted">Total Staff</div></div>
      <div className="card stat-card"><div className="stat-big">{summary.totalStudents}</div><div className="muted">Total Students</div></div>
      <div className="card stat-card"><div className="stat-big">{summary.activeDriversOnRoute}</div><div className="muted">Drivers Active On-Route</div></div>
    </div>
  );
}

function UsersTab() {
  const [users, setUsers] = useState([]);
  const [showForm, setShowForm] = useState(false);
  const [activeUserTab, setActiveUserTab] = useState('Drivers');
  const [error, setError] = useState('');
  const [geofences, setGeofences] = useState([]);
  const [totalAmount, setTotalAmount] = useState('');
  const [amountPaid, setAmountPaid] = useState('');
  const [editingStudent, setEditingStudent] = useState(null);
  const [editPaidAmount, setEditPaidAmount] = useState('');
  const [editGeofenceId, setEditGeofenceId] = useState('');
  const [editError, setEditError] = useState('');
  const [editSaving, setEditSaving] = useState(false);

  const [form, setForm] = useState({
    fullName: '',
    phone: '',
    role: 'STUDENT',
    staffType: '',
    shiftStart: '09:00',
    shiftEnd: '17:00',
    geofenceId: ''
  });

  function load() {
    client.get('/admin/users').then((res) => setUsers(res.data)).catch((err) => setError(err.message));
    client.get('/admin/geofences').then((res) => setGeofences(res.data)).catch((err) => setError(err.message));
  }

  useEffect(() => {
    load();
  }, []);

  function resetForm() {
    setForm({ fullName: '', phone: '', role: 'STUDENT', staffType: '', shiftStart: '09:00', shiftEnd: '17:00', geofenceId: '' });
    setTotalAmount('');
    setAmountPaid('');
    setError('');
  }

  async function handleCreate(e) {
    e.preventDefault();
    setError('');

    try {
      const total = Number(totalAmount || 0);
      const paid = Number(amountPaid || 0);

      if (form.role === 'STUDENT') {
        if (total < 0 || paid < 0) {
          setError('Amount cannot be negative.');
          return;
        }
        if (paid > total) {
          setError('Amount paid cannot be greater than total course amount.');
          return;
        }
      }

      const payload = {
        ...form,
        staffType: form.role === 'STAFF' ? form.staffType : null,
        geofenceId: form.geofenceId ? Number(form.geofenceId) : null,
        totalCourseAmount: form.role === 'STUDENT' ? total : 0,
        amountPaid: form.role === 'STUDENT' ? paid : 0
      };

      await client.post('/admin/users', payload);
      setShowForm(false);
      resetForm();
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function toggleActive(u) {
    try {
      await client.patch(`/admin/users/${u.id}/active?active=${!u.active}`);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function unlock(u) {
    try {
      await client.patch(`/admin/users/${u.id}/unlock`);
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  function openStudentEdit(student) {
    setEditingStudent(student);
    setEditPaidAmount(String(student.amountPaid ?? 0));
    setEditGeofenceId(student.assignedGeofenceId ? String(student.assignedGeofenceId) : '');
    setEditError('');
  }

  const hasStudentEditChanges = editingStudent && (
    String(editingStudent.amountPaid ?? 0) !== String(editPaidAmount) ||
    String(editingStudent.assignedGeofenceId ?? '') !== String(editGeofenceId)
  );

  function closeStudentEdit() {
    if (editSaving) return;
    setEditingStudent(null);
    setEditPaidAmount('');
    setEditGeofenceId('');
    setEditError('');
  }

  async function saveStudentEdit() {
    if (!editingStudent) return;

    setEditError('');

    const paid = Number(editPaidAmount || 0);
    const total = Number(editingStudent.totalAmount || 0);

    if (paid < 0) {
      setEditError('Amount paid cannot be negative.');
      return;
    }

    if (paid > total) {
      setEditError('Amount paid cannot be greater than total course amount.');
      return;
    }

    if (!editGeofenceId) {
      setEditError('Please select a location.');
      return;
    }

    setEditSaving(true);

    try {
      const payload = {
        fullName: editingStudent.fullName,
        phone: editingStudent.phone,
        role: 'STUDENT',
        staffType: null,
        shiftStart: editingStudent.shiftStart || '09:00',
        shiftEnd: editingStudent.shiftEnd || '17:00',
        geofenceId: Number(editGeofenceId),
        totalCourseAmount: total,
        amountPaid: paid
      };

      await client.put(`/admin/users/${editingStudent.id}`, payload);
      closeStudentEdit();
      load();
    } catch (err) {
      setEditError(err.message);
    } finally {
      setEditSaving(false);
    }
  }

  const drivers = users.filter((u) => u.role === 'STAFF' && u.staffType === 'DRIVER');
  const students = users.filter((u) => u.role === 'STUDENT');
  const otherUsers = users.filter((u) => !(u.role === 'STAFF' && u.staffType === 'DRIVER') && u.role !== 'STUDENT');

  function renderDrivers() {
    return (
      <div>
        <h3>Drivers ({drivers.length})</h3>
        {drivers.length === 0 ? <p className="muted">No drivers found.</p> : (
          <table className="table">
            <thead>
              <tr><th>#</th><th>Name</th><th>Phone</th><th>Location</th><th>Role</th><th>Status</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {drivers.map((u, index) => (
                <tr key={u.id}>
                  <td>{index + 1}</td>
                  <td>{u.fullName}</td>
                  <td>{u.phone}</td>
                  <td>{u.assignedGeofenceName || '—'}</td>
                  <td>{u.role} · {u.staffType}</td>
                  <td><span className={`status-pill ${u.active ? 'status-present_on_time' : 'status-absent'}`}>{u.active ? 'Active' : 'Inactive'}</span></td>
                  <td className="actions-cell">
                    <button className="btn btn-ghost btn-sm" onClick={() => toggleActive(u)}>{u.active ? 'Deactivate' : 'Activate'}</button>
                    <button className="btn btn-ghost btn-sm" onClick={() => unlock(u)}>Unlock OTP</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    );
  }

  function renderStudents() {
    return (
      <div>
        <h3>Students ({students.length})</h3>
        {students.length === 0 ? <p className="muted">No students found.</p> : (
          <table className="table">
            <thead>
              <tr><th>#</th><th>Name</th><th>Phone</th><th>Location</th><th>Total Fee</th><th>Paid</th><th>Balance</th><th>Status</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {students.map((u, index) => {
                const totalFee = Number(u.totalAmount || 0);
                const paid = Number(u.amountPaid || 0);
                const balance = Math.max(0, totalFee - paid);

                return (
                  <tr key={u.id}>
                    <td>{index + 1}</td>
                    <td>{u.fullName}</td>
                    <td>{u.phone}</td>
                    <td>{u.assignedGeofenceName || '—'}</td>
                    <td>₹{totalFee.toFixed(2)}</td>
                    <td>₹{paid.toFixed(2)}</td>
                    <td>₹{balance.toFixed(2)}</td>
                    <td><span className={`status-pill ${u.active ? 'status-present_on_time' : 'status-absent'}`}>{u.active ? 'Active' : 'Inactive'}</span></td>
                    <td className="actions-cell">
                      <button className="btn btn-ghost btn-sm" onClick={() => toggleActive(u)}>{u.active ? 'Deactivate' : 'Activate'}</button>
                      <button className="btn btn-ghost btn-sm" onClick={() => openStudentEdit(u)}>Update</button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    );
  }

  function renderOtherUsers() {
    return (
      <div>
        <h3>Other Users ({otherUsers.length})</h3>
        {otherUsers.length === 0 ? <p className="muted">No other users found.</p> : (
          <table className="table">
            <thead>
              <tr><th>#</th><th>Name</th><th>Phone</th><th>Role</th><th>Location</th><th>Status</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {otherUsers.map((u, index) => (
                <tr key={u.id}>
                  <td>{index + 1}</td>
                  <td>{u.fullName}</td>
                  <td>{u.phone}</td>
                  <td>{u.role}{u.staffType ? ` · ${u.staffType}` : ''}</td>
                  <td>{u.assignedGeofenceName || '—'}</td>
                  <td><span className={`status-pill ${u.active ? 'status-present_on_time' : 'status-absent'}`}>{u.active ? 'Active' : 'Inactive'}</span></td>
                  <td className="actions-cell">
                    <button className="btn btn-ghost btn-sm" onClick={() => toggleActive(u)}>{u.active ? 'Deactivate' : 'Activate'}</button>
                    <button className="btn btn-ghost btn-sm" onClick={() => unlock(u)}>Unlock OTP</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    );
  }

  return (
    <div className="card">
      <div className="card-header-row">
        <h3>Users ({users.length})</h3>
        <button className="btn btn-primary" onClick={() => { if (showForm) resetForm(); setShowForm(!showForm); }}>{showForm ? 'Cancel' : '+ Add User'}</button>
      </div>

      {showForm && (
        <form className="inline-form" onSubmit={handleCreate}>
          <div className="form-grid">
            <input placeholder="Full Name" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <input placeholder="Phone" required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <select value={form.role} onChange={(e) => { const role = e.target.value; setForm({ ...form, role, staffType: '', geofenceId: '' }); if (role !== 'STUDENT') { setTotalAmount(''); setAmountPaid(''); } }}>
              <option value="STUDENT">Student</option>
              <option value="STAFF">Staff</option>
              <option value="ADMIN">Admin</option>
            </select>

            {form.role === 'STAFF' && (
              <select value={form.staffType} onChange={(e) => setForm({ ...form, staffType: e.target.value })} required>
                <option value="">Staff Type...</option>
                <option value="DRIVER">Driver</option>
                <option value="INSTRUCTOR">Instructor</option>
                <option value="OFFICE_STAFF">Office Staff</option>
              </select>
            )}

            <input type="time" value={form.shiftStart} onChange={(e) => setForm({ ...form, shiftStart: e.target.value })} />
            <input type="time" value={form.shiftEnd} onChange={(e) => setForm({ ...form, shiftEnd: e.target.value })} />

            {(form.role === 'STAFF' || form.role === 'STUDENT') && (
              <select value={form.geofenceId} onChange={(e) => setForm({ ...form, geofenceId: e.target.value })} required={form.role === 'STUDENT'}>
                <option value="">Select Location...</option>
                {geofences.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
              </select>
            )}

            {form.role === 'STUDENT' && (
              <>
                <input type="number" min="0" step="1" placeholder="Total Course Amount" value={totalAmount} onChange={(e) => setTotalAmount(e.target.value)} />
                <input type="number" min="0" step="1" placeholder="Amount Paid" value={amountPaid} onChange={(e) => setAmountPaid(e.target.value)} />
                <div className="muted">Balance: ₹{Math.max(0, Number(totalAmount || 0) - Number(amountPaid || 0)).toFixed(2)}</div>
              </>
            )}
          </div>

          {error && <div className="form-error">{error}</div>}
          <button className="btn btn-primary" type="submit">Create User</button>
        </form>
      )}

      {editingStudent && (
        <div className="card" style={{ marginTop: '24px' }}>
          <div className="card-header-row">
            <h3>Update Student: {editingStudent.fullName}</h3>
            <button className="btn btn-ghost" onClick={closeStudentEdit}>Cancel</button>
          </div>

          <div className="form-grid">
            <input value={editingStudent.fullName || ''} disabled title="Student name cannot be changed here" />
            <input value={editingStudent.phone || ''} disabled title="Phone number cannot be changed here" />

            <select value={editGeofenceId} onChange={(e) => setEditGeofenceId(e.target.value)}>
              <option value="">Select Location...</option>
              {geofences.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
            </select>

            <input type="number" value={Number(editingStudent.totalAmount || 0)} disabled title="Total course fee cannot be changed here" />

            <input type="number" min="0" step="1" value={editPaidAmount} onChange={(e) => setEditPaidAmount(e.target.value)} placeholder="Amount Paid" />

            <div className="muted">Balance: ₹{Math.max(0, Number(editingStudent.totalAmount || 0) - Number(editPaidAmount || 0)).toFixed(2)}</div>
          </div>

          {editError && <div className="form-error">{editError}</div>}

          <button className="btn btn-primary" onClick={saveStudentEdit} disabled={editSaving || !hasStudentEditChanges}>{editSaving ? 'Saving...' : 'Save Changes'}</button>
        </div>
      )}

      <div className="tabs" style={{ marginTop: '24px' }}>
        <button className={`tab ${activeUserTab === 'Drivers' ? 'tab-active' : ''}`} onClick={() => setActiveUserTab('Drivers')}>Drivers ({drivers.length})</button>
        <button className={`tab ${activeUserTab === 'Students' ? 'tab-active' : ''}`} onClick={() => setActiveUserTab('Students')}>Students ({students.length})</button>
        {otherUsers.length > 0 && <button className={`tab ${activeUserTab === 'Other Users' ? 'tab-active' : ''}`} onClick={() => setActiveUserTab('Other Users')}>Other Users ({otherUsers.length})</button>}
      </div>

      <div style={{ marginTop: '24px' }}>
        {activeUserTab === 'Drivers' && renderDrivers()}
        {activeUserTab === 'Students' && renderStudents()}
        {activeUserTab === 'Other Users' && renderOtherUsers()}
      </div>
    </div>
  );
}

function GeofencesTab() {
  const [geofences, setGeofences] = useState([]);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ name: '', latitude: '', longitude: '', radiusMeters: 300 });
  const [error, setError] = useState('');

  function load() {
    client.get('/admin/geofences').then((res) => setGeofences(res.data)).catch((err) => setError(err.message));
  }

  useEffect(() => {
    load();
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setError('');

    try {
      await client.post('/admin/geofences', { ...form, latitude: Number(form.latitude), longitude: Number(form.longitude), radiusMeters: Number(form.radiusMeters) });
      setShowForm(false);
      setForm({ name: '', latitude: '', longitude: '', radiusMeters: 300 });
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card">
      <div className="card-header-row">
        <h3>Geofences (Check-in/out Zones)</h3>
        <button className="btn btn-primary" onClick={() => setShowForm(!showForm)}>{showForm ? 'Cancel' : '+ Add Geofence'}</button>
      </div>

      {showForm && (
        <form className="inline-form" onSubmit={handleCreate}>
          <div className="form-grid">
            <input placeholder="Zone Name" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            <input placeholder="Latitude" required type="number" step="any" value={form.latitude} onChange={(e) => setForm({ ...form, latitude: e.target.value })} />
            <input placeholder="Longitude" required type="number" step="any" value={form.longitude} onChange={(e) => setForm({ ...form, longitude: e.target.value })} />
            <input placeholder="Radius (meters)" required type="number" value={form.radiusMeters} onChange={(e) => setForm({ ...form, radiusMeters: e.target.value })} />
          </div>

          {error && <div className="form-error">{error}</div>}
          <button className="btn btn-primary" type="submit">Create Geofence</button>
        </form>
      )}

      <table className="table">
        <thead><tr><th>#</th><th>Name</th><th>Lat / Lng</th><th>Radius (m)</th><th>Status</th></tr></thead>
        <tbody>
          {geofences.map((g, index) => (
            <tr key={g.id}>
              <td>{index + 1}</td>
              <td>{g.name}</td>
              <td>{Number(g.latitude).toFixed(5)}, {Number(g.longitude).toFixed(5)}</td>
              <td>{g.radiusMeters}</td>
              <td><span className={`status-pill ${g.active ? 'status-present_on_time' : 'status-absent'}`}>{g.active ? 'Active' : 'Inactive'}</span></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function LiveAttendanceTab() {
  const [records, setRecords] = useState([]);
  const [users, setUsers] = useState([]);
  const [activeAttendanceTab, setActiveAttendanceTab] = useState('Drivers');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  async function loadAttendance() {
    setLoading(true);
    setError('');

    try {
      const [attendanceRes, usersRes] = await Promise.all([client.get('/admin/attendance/today'), client.get('/admin/users')]);
      setRecords(Array.isArray(attendanceRes.data) ? attendanceRes.data : []);
      setUsers(Array.isArray(usersRes.data) ? usersRes.data : []);
    } catch (err) {
      setError(err.message || 'Failed to load attendance.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { loadAttendance(); }, []);

  const attendanceWithUser = records.map((record) => {
    const user = users.find((u) => Number(u.id) === Number(record.userId));
    return { ...record, role: user?.role || '', staffType: user?.staffType || '' };
  });

  const drivers = attendanceWithUser.filter((r) => r.role === 'STAFF' && r.staffType === 'DRIVER');
  const students = attendanceWithUser.filter((r) => r.role === 'STUDENT');

  function renderAttendanceTable(list) {
    return (
      <table className="table">
        <thead>
          <tr><th>#</th><th>User</th><th>Status</th><th>Check-In</th><th>Check-Out</th><th>GPS Validated</th></tr>
        </thead>
        <tbody>
          {list.map((r, index) => (
            <tr key={r.id}>
              <td>{index + 1}</td>
              <td>{r.userName || '—'}</td>
              <td><span className={`status-pill status-${String(r.status || 'UNKNOWN').toLowerCase()}`}>{String(r.status || 'UNKNOWN').replaceAll('_', ' ')}</span></td>
              <td>{r.checkInTime ? new Date(r.checkInTime).toLocaleTimeString() : '—'}</td>
              <td>{r.checkOutTime ? new Date(r.checkOutTime).toLocaleTimeString() : '—'}</td>
              <td>{r.geofenceValidatedCheckIn ? '✅ In' : ''} {r.geofenceValidatedCheckOut ? '✅ Out' : ''} {!r.geofenceValidatedCheckIn && !r.geofenceValidatedCheckOut ? '—' : ''}</td>
            </tr>
          ))}
        </tbody>
      </table>
    );
  }

  return (
    <div className="card">
      <div className="card-header-row">
        <h3>Today's Attendance ({records.length})</h3>
        <button className="btn btn-ghost btn-sm" onClick={loadAttendance} disabled={loading}>{loading ? 'Loading...' : 'Refresh'}</button>
      </div>

      {error && <div className="form-error">{error}</div>}

      {loading ? (
        <p className="muted">Loading today's attendance...</p>
      ) : (
        <>
          <div className="tabs" style={{ marginTop: '16px' }}>
            <button className={`tab ${activeAttendanceTab === 'Drivers' ? 'tab-active' : ''}`} onClick={() => setActiveAttendanceTab('Drivers')}>Drivers ({drivers.length})</button>
            <button className={`tab ${activeAttendanceTab === 'Students' ? 'tab-active' : ''}`} onClick={() => setActiveAttendanceTab('Students')}>Students ({students.length})</button>
          </div>

          <div style={{ marginTop: '16px' }}>
            {activeAttendanceTab === 'Drivers' && (drivers.length > 0 ? renderAttendanceTable(drivers) : <p className="muted">No driver attendance recorded today.</p>)}
            {activeAttendanceTab === 'Students' && (students.length > 0 ? renderAttendanceTable(students) : <p className="muted">No student attendance recorded today.</p>)}
          </div>
        </>
      )}
    </div>
  );
}

function PayrollTab() {
  const now = new Date();
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [year, setYear] = useState(now.getFullYear());
  const [rows, setRows] = useState([]);
  const [message, setMessage] = useState('');

  function load() {
    client.get(`/payroll?month=${month}&year=${year}`).then((res) => setRows(res.data));
  }

  useEffect(() => {
    load();
  }, [month, year]);

  async function generate() {
    setMessage('');
    const res = await client.post(`/payroll/generate?month=${month}&year=${year}`);
    setRows(res.data);
    setMessage('Payroll generated/refreshed for all active staff.');
  }

  async function approve(id) {
    await client.patch(`/payroll/${id}/approve`);
    load();
  }

  async function markPaid(id) {
    await client.patch(`/payroll/${id}/mark-paid`);
    load();
  }

  return (
    <div className="card">
      <div className="card-header-row">
        <h3>Payroll</h3>
        <div className="filter-row">
          <input type="number" value={month} min="1" max="12" onChange={(e) => setMonth(Number(e.target.value))} style={{ width: 70 }} />
          <input type="number" value={year} onChange={(e) => setYear(Number(e.target.value))} style={{ width: 90 }} />
          <button className="btn btn-primary" onClick={generate}>Generate Payroll</button>
        </div>
      </div>

      {message && <div className="form-success">{message}</div>}

      <table className="table">
        <thead><tr><th>Staff</th><th>Points</th><th>Rate</th><th>Gross Salary</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
          {rows.map((p) => (
            <tr key={p.id}>
              <td>{p.userName}</td>
              <td>{p.totalPoints}</td>
              <td>₹{p.pointRate}</td>
              <td>₹{p.grossSalary}</td>
              <td><span className={`status-pill status-${p.status.toLowerCase()}`}>{p.status}</span></td>
              <td className="actions-cell">
                {p.status === 'DRAFT' && <button className="btn btn-ghost btn-sm" onClick={() => approve(p.id)}>Approve</button>}
                {p.status === 'APPROVED' && <button className="btn btn-ghost btn-sm" onClick={() => markPaid(p.id)}>Mark Paid</button>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function OtpLogsTab() {
  const [logs, setLogs] = useState([]);

  useEffect(() => {
    client.get('/admin/otp-logs').then((res) => setLogs(res.data));
  }, []);

  return (
    <div className="card">
      <h3>OTP Delivery Logs</h3>

      <table className="table">
        <thead><tr><th>#</th><th>User</th><th>Phone</th><th>Generated At</th><th>Channel</th><th>Status</th><th>Used</th></tr></thead>
        <tbody>
          {logs.map((l, index) => (
            <tr key={l.id}>
              <td>{index + 1}</td>
              <td>{l.userName}</td>
              <td>{l.phone}</td>
              <td>{new Date(l.generatedAt).toLocaleString()}</td>
              <td>{l.deliveryChannel}</td>
              <td>{l.deliveryStatus}</td>
              <td>{l.used ? 'Yes' : 'No'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}