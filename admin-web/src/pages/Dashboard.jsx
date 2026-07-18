import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import StatsCard from '../components/StatsCard';
import ReportBadge from '../components/ReportBadge';
import Spinner from '../components/Spinner';
import { useToast } from '../components/ToastProvider';

function Dashboard() {
  const [stats, setStats] = useState(null);
  const [recentReports, setRecentReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const addToast = useToast();

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        const [statsRes, hazardsRes] = await Promise.all([
          api.get('/admin/stats'),
          api.get('/hazards')
        ]);
        
        if (statsRes.data.success) setStats(statsRes.data.data);
        if (hazardsRes.data.success) {
          // Take top 5
          setRecentReports(hazardsRes.data.data.slice(0, 5));
        }
      } catch (err) {
        addToast('Failed to load dashboard data', 'error');
      } finally {
        setLoading(false);
      }
    };
    
    fetchDashboardData();
  }, []);

  if (loading) return <Spinner />;

  return (
    <div>
      <h1 className="text-3xl font-bold mb-8">Dashboard Overview</h1>
      
      {stats && (
        <div className="grid grid-cols-4 gap-6 mb-8">
          <StatsCard title="Total Users" value={stats.total_users} color="#3b82f6" />
          <StatsCard title="Total Reports" value={stats.total_reports} color="#8b5cf6" />
          <StatsCard title="Open Reports" value={stats.open_reports} color="#f59e0b" />
          <StatsCard title="Resolved" value={stats.resolved_reports} color="#10b981" />
        </div>
      )}

      <div className="card">
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-2xl font-bold">Recent Reports</h2>
          <Link to="/reports" style={{ fontSize: '0.875rem' }}>View All &rarr;</Link>
        </div>
        
        <table className="data-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Type</th>
              <th>Status</th>
              <th>Date</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {recentReports.map(report => (
              <tr key={report.id}>
                <td style={{ fontWeight: '500' }}>#{report.id}</td>
                <td><ReportBadge type={report.hazard_type} /></td>
                <td><ReportBadge status={report.status} /></td>
                <td className="text-secondary">{new Date(report.created_at).toLocaleDateString()}</td>
                <td>
                  <Link to={`/reports/${report.id}`}>Review</Link>
                </td>
              </tr>
            ))}
            {recentReports.length === 0 && (
              <tr>
                <td colSpan="5" style={{ textAlign: 'center', padding: '2rem' }}>No recent reports found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default Dashboard;
