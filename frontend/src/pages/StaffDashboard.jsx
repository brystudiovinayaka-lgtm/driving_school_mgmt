import { useEffect, useState } from 'react';
import client from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';

function getLocation() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('Geolocation is not supported by this browser.'));
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (pos) =>
        resolve({
          latitude: pos.coords.latitude,
          longitude: pos.coords.longitude,
        }),
      (err) =>
        reject(new Error('Could not get GPS location: ' + err.message)),
      {
        enableHighAccuracy: true,
        timeout: 10000,
      }
    );
  });
}

export default function StaffDashboard() {
  const { user } = useAuth();

  const requiresGps =
    user.staffType === 'DRIVER' ||
    user.staffType === 'INSTRUCTOR';

  const isDriver = user.staffType === 'DRIVER';

  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);

  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [students, setStudents] = useState([]);
  const [studentLoading, setStudentLoading] = useState(false);
  const [studentError, setStudentError] = useState('');

  function loadData() {
    setLoading(true);

    const requests = [
      client.get('/attendance/me'),
    ];

    if (isDriver) {
      requests.push(
        client.get('/attendance/driver/students')
      );
    }

    Promise.all(requests)
      .then(([histRes, studentsRes]) => {
        setHistory(histRes.data);

        if (isDriver && studentsRes) {
          setStudents(studentsRes.data);
        }
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }

  useEffect(() => {
    loadData();
  }, []);

  const todayRecord = history.find(
    (h) =>
      h.date ===
      new Date().toISOString().slice(0, 10)
  );

  /*
   * ============================================
   * THIS MONTH'S ATTENDANCE
   * ============================================
   *
   * Points functionality has been removed.
   *
   * A status beginning with PRESENT is treated
   * as a present day.
   *
   * ABSENT is treated as an absent day.
   */

  const daysPresent = history.filter(
    (a) =>
      a.status &&
      a.status.toUpperCase().startsWith('PRESENT')
  ).length;

  const daysAbsent = history.filter(
    (a) =>
      a.status &&
      a.status.toUpperCase() === 'ABSENT'
  ).length;

  const totalWorkingDays =
    daysPresent + daysAbsent;

  const attendancePercentage =
    totalWorkingDays > 0
      ? Math.round(
          (daysPresent / totalWorkingDays) * 100
        )
      : 0;

  async function handleCheckIn() {
    setError('');
    setMessage('');
    setActionLoading(true);

    try {
      let body = {};

      if (requiresGps) {
        const loc = await getLocation();

        body = {
          latitude: loc.latitude,
          longitude: loc.longitude,
        };
      }

      await client.post(
        '/attendance/check-in',
        body
      );

      setMessage('Checked in successfully.');

      loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setActionLoading(false);
    }
  }

  async function handleCheckOut() {
    setError('');
    setMessage('');
    setActionLoading(true);

    try {
      let body = {};

      if (requiresGps) {
        const loc = await getLocation();

        body = {
          latitude: loc.latitude,
          longitude: loc.longitude,
        };
      }

      await client.post(
        '/attendance/check-out',
        body
      );

      setMessage('Checked out successfully.');

      loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setActionLoading(false);
    }
  }

  async function handleStudentAttendance(student) {
    setStudentError('');
    setStudentLoading(true);

    try {
      await client.post(
        `/attendance/driver/students/${student.studentId}/attendance`
      );

      const res = await client.get(
        '/attendance/driver/students'
      );

      setStudents(res.data);
    } catch (err) {
      setStudentError(err.message);
    } finally {
      setStudentLoading(false);
    }
  }

  return (
    <div className="app-shell">
      <Navbar />

      <main className="page-content">

        <h2 className="page-title">
          Welcome, {user.fullName}
        </h2>

        <p className="page-subtitle">
          Shift: {user.shiftStart} – {user.shiftEnd}{' '}
          {requiresGps &&
            '· GPS check-in/out required (geofenced)'}
        </p>

        {/* =========================================
            CHECK-IN / CHECK-OUT
           ========================================= */}

        <div className="card">
          <h3>Check-In / Check-Out</h3>

          <div className="checkinout-row">

            <button
              className="btn btn-primary"
              disabled={
                actionLoading ||
                todayRecord?.checkInTime
              }
              onClick={handleCheckIn}
            >
              {actionLoading
                ? 'Working...'
                : 'Check In'}
            </button>

            <button
              className="btn btn-secondary"
              disabled={
                actionLoading ||
                !todayRecord?.checkInTime ||
                todayRecord?.checkOutTime
              }
              onClick={handleCheckOut}
            >
              {actionLoading
                ? 'Working...'
                : 'Check Out'}
            </button>

          </div>

          {message && (
            <div className="form-success">
              {message}
            </div>
          )}

          {error && (
            <div className="form-error">
              {error}
            </div>
          )}

          {todayRecord && (
            <div className="today-summary">

              <span
                className={`status-pill status-${todayRecord.status.toLowerCase()}`}
              >
                {todayRecord.status.replaceAll(
                  '_',
                  ' '
                )}
              </span>

              <span>
                In:{' '}
                {todayRecord.checkInTime
                  ? new Date(
                      todayRecord.checkInTime
                    ).toLocaleTimeString()
                  : '—'}
              </span>

              <span>
                Out:{' '}
                {todayRecord.checkOutTime
                  ? new Date(
                      todayRecord.checkOutTime
                    ).toLocaleTimeString()
                  : '—'}
              </span>

            </div>
          )}
        </div>

        {/* =========================================
            DRIVER → TODAY'S STUDENTS
           ========================================= */}

        {isDriver && (
          <div className="card">

            <div className="card-header-row">

              <div>
                <h3>Today's Students</h3>

                <p className="muted">
                  Students assigned to your location
                </p>
              </div>

            </div>

            {studentError && (
              <div className="form-error">
                {studentError}
              </div>
            )}

            {studentLoading && (
              <p className="muted">
                Loading students...
              </p>
            )}

            {!studentLoading &&
              students.length === 0 && (
                <p className="muted">
                  No students are assigned to
                  your location.
                </p>
              )}

            {!studentLoading &&
              students.length > 0 && (
                <div className="student-attendance-list">

                  {students.map((student) => (

                    <label
                      key={student.studentId}
                      className="student-attendance-row"
                    >

                      <input
                        type="checkbox"
                        checked={
                          student.presentToday
                        }
                        disabled={
                          student.presentToday ||
                          studentLoading
                        }
                        onChange={() =>
                          handleStudentAttendance(
                            student
                          )
                        }
                      />

                      <span className="student-attendance-name">
                        {student.studentName}
                      </span>

                      <span
                        className={
                          student.presentToday
                            ? 'status-pill status-present_on_time'
                            : 'status-pill status-absent'
                        }
                      >
                        {student.presentToday
                          ? 'Present'
                          : 'Not Marked'}
                      </span>

                      {student.markedAt && (
                        <span className="muted">
                          {new Date(
                            student.markedAt
                          ).toLocaleTimeString()}
                        </span>
                      )}

                    </label>

                  ))}

                </div>
              )}

          </div>
        )}

        {/* =========================================
            THIS MONTH'S ATTENDANCE
           ========================================= */}

        <div className="grid-2">

          <div className="card">

            <h3>This Month's Attendance</h3>

            <div
              className="stat-grid"
              style={{ marginTop: '16px' }}
            >

              <div>
                <div className="stat-big">
                  {daysPresent}
                </div>

                <div className="muted">
                  Days Present
                </div>
              </div>

              <div>
                <div className="stat-big">
                  {daysAbsent}
                </div>

                <div className="muted">
                  Days Absent
                </div>
              </div>

              <div>
                <div className="stat-big">
                  {totalWorkingDays}
                </div>

                <div className="muted">
                  Working Days
                </div>
              </div>

              <div>
                <div className="stat-big">
                  {attendancePercentage}%
                </div>

                <div className="muted">
                  Attendance
                </div>
              </div>

            </div>

          </div>

          {/* =========================================
              ATTENDANCE HISTORY
             ========================================= */}

          <div className="card">

            <h3>Attendance History</h3>

            {loading && (
              <p className="muted">
                Loading...
              </p>
            )}

            {!loading &&
              history.length === 0 && (
                <p className="muted">
                  No attendance records found.
                </p>
              )}

            {history.length > 0 && (
              <table className="table">

                <thead>
                  <tr>
                    <th>Date</th>
                    <th>In</th>
                    <th>Out</th>
                    <th>Status</th>
                  </tr>
                </thead>

                <tbody>

                  {history
                    .slice(0, 10)
                    .map((h) => (

                      <tr key={h.id}>

                        <td>
                          {h.date}
                        </td>

                        <td>
                          {h.checkInTime
                            ? new Date(
                                h.checkInTime
                              ).toLocaleTimeString()
                            : '—'}
                        </td>

                        <td>
                          {h.checkOutTime
                            ? new Date(
                                h.checkOutTime
                              ).toLocaleTimeString()
                            : '—'}
                        </td>

                        <td>
                          <span
                            className={`status-pill status-${h.status.toLowerCase()}`}
                          >
                            {h.status.replaceAll(
                              '_',
                              ' '
                            )}
                          </span>
                        </td>

                      </tr>

                    ))}

                </tbody>

              </table>
            )}

          </div>

        </div>

      </main>
    </div>
  );
}