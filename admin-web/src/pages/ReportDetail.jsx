import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api/client';
import ReportBadge from '../components/ReportBadge';
import Spinner from '../components/Spinner';
import { useToast } from '../components/ToastProvider';
import LocationName from '../components/LocationName';

function ReportDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const addToast = useToast();
  
  const [status, setStatus] = useState('');
  const [savingStatus, setSavingStatus] = useState(false);

  useEffect(() => {
    const fetchDetail = async () => {
      try {
        const res = await api.get(`/hazards/${id}`);
        if (res.data.success) {
          setReport(res.data.data);
          setStatus(res.data.data.status);
        }
      } catch (err) {
        addToast('Failed to load report details.', 'error');
      } finally {
        setLoading(false);
      }
    };
    fetchDetail();
  }, [id]);

  const handleStatusUpdate = async () => {
    setSavingStatus(true);
    try {
      const res = await api.patch(`/hazards/${id}/status`, { status });
      if (res.data.success) {
        setReport(prev => ({ ...prev, status: res.data.data.status }));
        addToast('Status updated successfully!', 'success');
      }
    } catch (err) {
      addToast('Failed to update status.', 'error');
    } finally {
      setSavingStatus(false);
    }
  };

  const [confirmDelete, setConfirmDelete] = useState(false);

  const handleDelete = async () => {
    if (!confirmDelete) {
      setConfirmDelete(true);
      return;
    }

    try {
      const res = await api.delete(`/hazards/${id}`);
      if (res.data.success) {
        addToast('Report deleted successfully.', 'success');
        navigate('/reports');
      }
    } catch (err) {
      addToast(err.response?.data?.error || 'Failed to delete report.', 'error');
      setConfirmDelete(false);
    }
  };

  if (loading) return <Spinner />;
  if (!report) return <div style={{ textAlign: 'center', padding: '3rem' }}>Report not found or failed to load.</div>;

  return (
    <div>
      <div className="flex justify-between items-center mb-8">
        <h1 className="text-3xl font-bold">Report #{report.id}</h1>
        <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
          {confirmDelete && (
            <button 
              type="button"
              onClick={() => setConfirmDelete(false)} 
              style={{ backgroundColor: 'transparent', color: 'var(--text-secondary)', border: '1px solid var(--border-color)' }}
            >
              Cancel
            </button>
          )}
          <button 
            type="button"
            onClick={handleDelete} 
            style={{ backgroundColor: confirmDelete ? '#b91c1c' : '#dc2626' }}
          >
            {confirmDelete ? 'Click to Confirm Delete' : 'Delete Report'}
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-6">
        <div className="card">
          <h2 className="text-2xl font-bold mb-4">Details</h2>
          <div style={{ display: 'grid', gap: '1rem' }}>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600 }}>Type</div>
              <div className="mt-4"><ReportBadge type={report.hazard_type} /></div>
            </div>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600 }}>Description</div>
              <div>{report.description}</div>
            </div>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600, marginBottom: '0.25rem' }}>Location / Road</div>
              <LocationName latitude={report.latitude} longitude={report.longitude} locationName={report.location_name} />
            </div>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600 }}>Reported By</div>
              <div>{report.full_name} (@{report.username})</div>
            </div>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600 }}>Date</div>
              <div>{new Date(report.created_at).toLocaleString()}</div>
            </div>
            <div>
              <div className="text-secondary" style={{ fontSize: '0.875rem', fontWeight: 600 }}>User Agent</div>
              <div style={{ fontSize: '0.875rem' }}>{report.user_agent}</div>
            </div>
          </div>
        </div>

        <div>
          <div className="card mb-6">
            <h2 className="text-2xl font-bold mb-4">Status Management</h2>
            <div className="flex gap-4">
              <select 
                className="input-field" 
                value={status} 
                onChange={e => setStatus(e.target.value)}
                style={{ flexGrow: 1 }}
              >
                <option value="new">New</option>
                <option value="investigating">Investigating</option>
                <option value="resolved">Resolved</option>
              </select>
              <button 
                onClick={handleStatusUpdate} 
                disabled={savingStatus || status === report.status}
              >
                {savingStatus ? 'Saving...' : 'Update Status'}
              </button>
            </div>
          </div>

          <div className="card">
            <h2 className="text-2xl font-bold mb-4">Photo Evidence</h2>
            {report.photo_url ? (
              <img 
                src={`${(import.meta.env.VITE_API_BASE_URL || 'http://localhost:3000').replace(/\/api\/?$/, '')}${report.photo_url}`} 
                alt="Hazard Evidence" 
                style={{ width: '100%', borderRadius: 'var(--radius-md)' }}
              />
            ) : (
              <div style={{ padding: '3rem', textAlign: 'center', backgroundColor: 'var(--bg-color)', borderRadius: 'var(--radius-md)', color: 'var(--text-secondary)' }}>
                No photo provided.
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export default ReportDetail;
