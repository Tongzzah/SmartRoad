import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import ReportBadge from '../components/ReportBadge';
import Spinner from '../components/Spinner';
import { useToast } from '../components/ToastProvider';
import LocationName from '../components/LocationName';

function ManageReports() {
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const addToast = useToast();
  
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [typeFilter, setTypeFilter] = useState('');

  const fetchReports = async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (search) params.append('search', search);
      if (statusFilter) params.append('status', statusFilter);
      if (typeFilter) params.append('type', typeFilter);
      
      const res = await api.get(`/hazards?${params.toString()}`);
      if (res.data.success) {
        setReports(res.data.data);
      }
    } catch (err) {
      addToast('Failed to fetch reports.', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleDeleteReport = async (id) => {
    if (window.confirm(`Are you sure you want to delete report #${id}?`)) {
      try {
        const res = await api.delete(`/hazards/${id}`);
        if (res.data.success) {
          addToast(`Report #${id} deleted successfully.`, 'success');
          setReports(prev => prev.filter(r => r.id !== id));
        }
      } catch (err) {
        addToast(err.response?.data?.error || 'Failed to delete report.', 'error');
      }
    }
  };

  useEffect(() => {
    fetchReports();
  }, [search, statusFilter, typeFilter]);

  return (
    <div>
      <h1 className="text-3xl font-bold mb-8">Manage Reports</h1>
      
      <div className="card mb-8">
        <div className="grid grid-cols-4 gap-4">
          <div>
            <label style={{ display: 'block', fontSize: '0.875rem', marginBottom: '0.5rem', fontWeight: 500 }}>Search Description</label>
            <input 
              type="text" 
              className="input-field" 
              placeholder="Search..." 
              value={search}
              onChange={e => setSearch(e.target.value)}
            />
          </div>
          <div>
            <label style={{ display: 'block', fontSize: '0.875rem', marginBottom: '0.5rem', fontWeight: 500 }}>Status</label>
            <select className="input-field" value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="new">New</option>
              <option value="investigating">Investigating</option>
              <option value="resolved">Resolved</option>
            </select>
          </div>
          <div>
            <label style={{ display: 'block', fontSize: '0.875rem', marginBottom: '0.5rem', fontWeight: 500 }}>Hazard Type</label>
            <select className="input-field" value={typeFilter} onChange={e => setTypeFilter(e.target.value)}>
              <option value="">All Types</option>
              <option value="pothole">Pothole</option>
              <option value="flood">Flood</option>
              <option value="accident">Accident</option>
              <option value="fallen_tree">Fallen Tree</option>
              <option value="road_sign">Road Sign</option>
              <option value="traffic_light">Traffic Light</option>
              <option value="roadblock">Roadblock</option>
            </select>
          </div>
          <div className="flex items-center" style={{ paddingTop: '1.5rem' }}>
            <button onClick={fetchReports} style={{ width: '100%' }}>Refresh</button>
          </div>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <Spinner />
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Type</th>
                <th>Description</th>
                <th>Location / Road</th>
                <th>Status</th>
                <th>Date</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {reports.map(report => (
                <tr key={report.id}>
                  <td style={{ fontWeight: '500' }}>#{report.id}</td>
                  <td><ReportBadge type={report.hazard_type} /></td>
                  <td style={{ maxWidth: '250px', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    {report.description || 'No description'}
                  </td>
                  <td>
                    <LocationName latitude={report.latitude} longitude={report.longitude} locationName={report.location_name} compact={true} />
                  </td>
                  <td><ReportBadge status={report.status} /></td>
                  <td className="text-secondary">{new Date(report.created_at).toLocaleDateString()}</td>
                  <td>
                    <Link to={`/reports/${report.id}`}>View Details</Link>
                  </td>
                </tr>
              ))}
              {reports.length === 0 && (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', padding: '2rem' }}>No reports found matching your criteria.</td>
                </tr>
              )}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

export default ManageReports;
