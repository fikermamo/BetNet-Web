import { useEffect, useState } from 'react';
import { inspectionApi } from '../api/services';
import { PortalLayout } from '../components/Layout';
import { EmptyState, ErrorBanner, formatDate, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';

export function InspectorAssignmentsPage() {
  const [items, setItems] = useState([]);
  const [selected, setSelected] = useState(null);
  const [scheduleAt, setScheduleAt] = useState('');
  const [result, setResult] = useState('PASSED');
  const [findings, setFindings] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    setLoading(true);
    inspectionApi.myAssignments({ page: 0, size: 30 })
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  const submitSchedule = async (e) => {
    e.preventDefault();
    if (!selected || !scheduleAt) return;
    setError(null);
    setSuccess('');
    try {
      await inspectionApi.schedule(selected.id, new Date(scheduleAt).toISOString());
      setSuccess('Inspection scheduled.');
      load();
    } catch (err) {
      setError(err);
    }
  };

  const submitReport = async (e) => {
    e.preventDefault();
    if (!selected) return;
    setError(null);
    setSuccess('');
    try {
      await inspectionApi.submitReport(selected.id, {
        inspectionDate: new Date().toISOString(),
        inspectionResult: result,
        findings,
      });
      setFindings('');
      setSelected(null);
      setSuccess('Inspection findings submitted. Administrator will make the final property decision.');
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Inspector Assignments</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      {loading ? <LoadingState /> : items.length === 0 ? <EmptyState title="No inspection assignments" /> : (
        <div className="table-wrap" style={{ marginBottom: '24px' }}>
          <table>
            <thead><tr><th>Property</th><th>City</th><th>Status</th><th>Scheduled</th><th>Action</th></tr></thead>
            <tbody>
              {items.map((ins) => (
                <tr key={ins.id}>
                  <td><strong>{ins.propertyTitle}</strong></td>
                  <td>{ins.propertyCity}</td>
                  <td><StatusBadge status={ins.inspectionResult} /></td>
                  <td>{formatDate(ins.scheduledAt)}</td>
                  <td><button type="button" className="btn btn-primary btn-sm" onClick={() => setSelected(ins)}>Manage</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selected && (
        <div className="grid-2">
          <form className="card" onSubmit={submitSchedule}>
            <h3>Schedule Inspection — {selected.propertyTitle}</h3>
            <div className="form-group"><label className="form-label">Scheduled Date & Time</label><input type="datetime-local" className="form-control" required value={scheduleAt} onChange={(e) => setScheduleAt(e.target.value)} /></div>
            <button type="submit" className="btn btn-outline">Update Schedule</button>
          </form>
          <form className="card" onSubmit={submitReport}>
            <h3>Submit Inspection Findings</h3>
            <div className="form-group">
              <label className="form-label">Inspection Result</label>
              <select className="form-control" value={result} onChange={(e) => setResult(e.target.value)}>
                <option value="PASSED">PASSED</option>
                <option value="FAILED">FAILED</option>
                <option value="COMPLETED">COMPLETED</option>
              </select>
            </div>
            <div className="form-group"><label className="form-label">Findings</label><textarea className="form-control" rows={4} required value={findings} onChange={(e) => setFindings(e.target.value)} /></div>
            <button type="submit" className="btn btn-gold">Submit Findings</button>
          </form>
        </div>
      )}
    </PortalLayout>
  );
}
